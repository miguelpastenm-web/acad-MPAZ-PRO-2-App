package cl.duoc.mpazpro.usuarios.service;

import cl.duoc.mpazpro.usuarios.dto.UsuarioResponse;
import cl.duoc.mpazpro.usuarios.dto.VinculoResponse;
import cl.duoc.mpazpro.usuarios.exception.ConflictoException;
import cl.duoc.mpazpro.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.mpazpro.usuarios.exception.ReglaNegocioException;
import cl.duoc.mpazpro.usuarios.model.EstadoVinculo;
import cl.duoc.mpazpro.usuarios.model.Rol;
import cl.duoc.mpazpro.usuarios.model.Usuario;
import cl.duoc.mpazpro.usuarios.model.Vinculo;
import cl.duoc.mpazpro.usuarios.repository.UsuarioRepository;
import cl.duoc.mpazpro.usuarios.repository.VinculoRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Vínculos apoderado-estudiante. El apoderado los solicita (PENDIENTE) y la UTP los
 * aprueba o rechaza desde su bandeja. La UTP también puede crear uno ya aprobado.
 */
@Service
public class VinculoService {

    private final VinculoRepository vinculos;
    private final UsuarioRepository usuarios;
    private final Clock clock;

    public VinculoService(VinculoRepository vinculos, UsuarioRepository usuarios, Clock clock) {
        this.vinculos = vinculos;
        this.usuarios = usuarios;
        this.clock = clock;
    }

    /** El apoderado pide vincularse con un estudiante por su correo. */
    public VinculoResponse solicitar(Integer apoderadoId, String correoEstudiante) {
        Usuario estudiante = usuarios.findByCorreo(UsuarioService.normalizar(correoEstudiante))
                .orElseThrow(() -> new ReglaNegocioException("No hay un estudiante registrado con ese correo"));
        return crear(apoderadoId, estudiante.getId(), EstadoVinculo.PENDIENTE);
    }

    /** La UTP vincula directamente; el vínculo queda aprobado. */
    public VinculoResponse vincularDirecto(Integer apoderadoId, Integer estudianteId) {
        return crear(apoderadoId, estudianteId, EstadoVinculo.APROBADO);
    }

    private VinculoResponse crear(Integer apoderadoId, Integer estudianteId, EstadoVinculo estado) {
        Usuario apoderado = buscarConRol(apoderadoId, Rol.APODERADO);
        Usuario estudiante = buscarConRol(estudianteId, Rol.ESTUDIANTE);
        if (vinculos.existsByApoderadoIdAndEstudianteId(apoderadoId, estudianteId)) {
            throw new ConflictoException("Ya existe un vínculo entre ese apoderado y ese estudiante");
        }
        Vinculo vinculo = new Vinculo();
        vinculo.setApoderadoId(apoderado.getId());
        vinculo.setEstudianteId(estudiante.getId());
        vinculo.setEstado(estado);
        vinculo.setFechaSolicitud(clock.millis());
        return respuesta(vinculos.save(vinculo), apoderado, estudiante);
    }

    /** Bandeja de la UTP; sin estado devuelve todos. */
    public List<VinculoResponse> listar(EstadoVinculo estado) {
        List<Vinculo> lista = estado == null ? vinculos.findAll() : vinculos.findByEstado(estado);
        return lista.stream().map(this::respuesta).toList();
    }

    public List<VinculoResponse> listarDeApoderado(Integer apoderadoId) {
        buscarConRol(apoderadoId, Rol.APODERADO);
        return vinculos.findByApoderadoId(apoderadoId).stream().map(this::respuesta).toList();
    }

    /** Estudiantes que el apoderado puede ver: solo los de vínculos aprobados. */
    public List<UsuarioResponse> estudiantesAprobados(Integer apoderadoId) {
        buscarConRol(apoderadoId, Rol.APODERADO);
        return vinculos.findByApoderadoIdAndEstado(apoderadoId, EstadoVinculo.APROBADO).stream()
                .map(v -> usuarios.findById(v.getEstudianteId()))
                .flatMap(java.util.Optional::stream)
                .map(UsuarioResponse::desde)
                .toList();
    }

    /** Aprueba la solicitud y activa la cuenta del apoderado (la UTP valida cuenta y vínculo). */
    public VinculoResponse aprobar(Integer vinculoId) {
        VinculoResponse aprobado = resolver(vinculoId, EstadoVinculo.APROBADO);
        usuarios.findById(aprobado.apoderadoId()).ifPresent(apoderado -> {
            apoderado.setActivo(true);
            usuarios.save(apoderado);
        });
        return aprobado;
    }

    /** Indica si el apoderado espera que la UTP revise alguna solicitud. */
    public boolean tieneSolicitudPendiente(Integer apoderadoId) {
        return !vinculos.findByApoderadoIdAndEstado(apoderadoId, EstadoVinculo.PENDIENTE).isEmpty();
    }

    /** Rechaza la solicitud; si el apoderado no tenía la cuenta activa, sigue inactiva. */
    public VinculoResponse rechazar(Integer vinculoId) {
        return resolver(vinculoId, EstadoVinculo.RECHAZADO);
    }

    private VinculoResponse resolver(Integer vinculoId, EstadoVinculo nuevoEstado) {
        Vinculo vinculo = buscar(vinculoId);
        if (vinculo.getEstado() != EstadoVinculo.PENDIENTE) {
            throw new ReglaNegocioException("El vínculo ya fue " + vinculo.getEstado().name().toLowerCase());
        }
        vinculo.setEstado(nuevoEstado);
        return respuesta(vinculos.save(vinculo));
    }

    public void eliminar(Integer vinculoId) {
        vinculos.delete(buscar(vinculoId));
    }

    private Vinculo buscar(Integer vinculoId) {
        return vinculos.findById(vinculoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El vínculo " + vinculoId + " no existe"));
    }

    private Usuario buscarConRol(Integer id, Rol rol) {
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario " + id + " no existe"));
        if (usuario.getRol() != rol) {
            throw new ReglaNegocioException("El usuario " + id + " no tiene el rol " + rol);
        }
        return usuario;
    }

    private VinculoResponse respuesta(Vinculo vinculo) {
        Usuario apoderado = usuarios.findById(vinculo.getApoderadoId()).orElse(null);
        Usuario estudiante = usuarios.findById(vinculo.getEstudianteId()).orElse(null);
        return respuesta(vinculo, apoderado, estudiante);
    }

    private VinculoResponse respuesta(Vinculo vinculo, Usuario apoderado, Usuario estudiante) {
        return new VinculoResponse(vinculo.getId(), vinculo.getApoderadoId(),
                apoderado == null ? null : apoderado.getNombreCompleto(),
                vinculo.getEstudianteId(),
                estudiante == null ? null : estudiante.getNombreCompleto(),
                estudiante == null ? null : estudiante.getCorreo(),
                vinculo.getEstado(), vinculo.getFechaSolicitud());
    }
}
