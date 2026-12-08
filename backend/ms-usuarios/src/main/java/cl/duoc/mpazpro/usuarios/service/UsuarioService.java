package cl.duoc.mpazpro.usuarios.service;

import cl.duoc.mpazpro.usuarios.dto.CambioPasswordRequest;
import cl.duoc.mpazpro.usuarios.dto.PerfilRequest;
import cl.duoc.mpazpro.usuarios.dto.UsuarioRequest;
import cl.duoc.mpazpro.usuarios.dto.UsuarioResponse;
import cl.duoc.mpazpro.usuarios.exception.ConflictoException;
import cl.duoc.mpazpro.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.mpazpro.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.mpazpro.usuarios.model.Rol;
import cl.duoc.mpazpro.usuarios.model.Usuario;
import cl.duoc.mpazpro.usuarios.repository.UsuarioRepository;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Gestión de cuentas (UTP) y edición del perfil propio. */
@Service
public class UsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder encoder, Clock clock) {
        this.repository = repository;
        this.encoder = encoder;
        this.clock = clock;
    }

    /** Los correos se guardan sin espacios y en minúscula para que el login no dependa de eso. */
    static String normalizar(String correo) {
        return correo == null ? null : correo.trim().toLowerCase(Locale.ROOT);
    }

    public List<UsuarioResponse> listar(Rol rol) {
        return repository.findAll().stream()
                .filter(u -> rol == null || u.getRol() == rol)
                .map(UsuarioResponse::desde)
                .toList();
    }

    public Usuario buscar(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario " + id + " no existe"));
    }

    public UsuarioResponse obtener(Integer id) {
        return UsuarioResponse.desde(buscar(id));
    }

    /** La UTP crea cuentas de cualquier rol. */
    public UsuarioResponse crear(UsuarioRequest request) {
        return UsuarioResponse.desde(guardarNuevo(request.nombre(), request.apellido(),
                request.correo(), request.password(), request.rol()));
    }

    Usuario guardarNuevo(String nombre, String apellido, String correo, String password, Rol rol) {
        String correoNormalizado = normalizar(correo);
        if (repository.existsByCorreo(correoNormalizado)) {
            throw new ConflictoException("El correo " + correoNormalizado + " ya está registrado");
        }
        Usuario usuario = Usuario.crear(rol);
        usuario.setNombre(nombre.trim());
        usuario.setApellido(apellido.trim());
        usuario.setCorreo(correoNormalizado);
        usuario.setPasswordHash(encoder.encode(password));
        usuario.setActivo(true);
        usuario.setFechaCreacion(clock.millis());
        return repository.save(usuario);
    }

    public UsuarioResponse actualizarPerfil(Integer id, PerfilRequest request) {
        Usuario usuario = buscar(id);
        String correoNuevo = normalizar(request.correo());
        if (!correoNuevo.equals(usuario.getCorreo()) && repository.existsByCorreo(correoNuevo)) {
            throw new ConflictoException("El correo " + correoNuevo + " ya está registrado");
        }
        usuario.setNombre(request.nombre().trim());
        usuario.setApellido(request.apellido().trim());
        usuario.setCorreo(correoNuevo);
        return UsuarioResponse.desde(repository.save(usuario));
    }

    public void cambiarPassword(Integer id, CambioPasswordRequest request) {
        Usuario usuario = buscar(id);
        if (!encoder.matches(request.passwordActual(), usuario.getPasswordHash())) {
            throw new CredencialesInvalidasException("La contraseña actual no es correcta");
        }
        usuario.setPasswordHash(encoder.encode(request.passwordNueva()));
        repository.save(usuario);
    }

    /** Borrado lógico: la cuenta queda inactiva y ya no puede iniciar sesión. */
    public void desactivar(Integer id) {
        Usuario usuario = buscar(id);
        usuario.setActivo(false);
        repository.save(usuario);
    }

    public UsuarioResponse reactivar(Integer id) {
        Usuario usuario = buscar(id);
        usuario.setActivo(true);
        return UsuarioResponse.desde(repository.save(usuario));
    }
}
