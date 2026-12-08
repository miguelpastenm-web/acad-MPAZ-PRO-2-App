package cl.duoc.mpazpro.usuarios.service;

import static cl.duoc.mpazpro.usuarios.service.Fixtures.RELOJ;
import static cl.duoc.mpazpro.usuarios.service.Fixtures.usuario;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VinculoServiceTest {

    @Mock
    private VinculoRepository vinculos;
    @Mock
    private UsuarioRepository usuarios;

    private VinculoService service;

    private final Usuario apoderado = usuario(10, Rol.APODERADO, "apoderado@mpaz.cl", "clave1234");
    private final Usuario estudiante = usuario(1, Rol.ESTUDIANTE, "estudiante@mpaz.cl", "clave1234");

    @BeforeEach
    void preparar() {
        service = new VinculoService(vinculos, usuarios, RELOJ);
    }

    private void existenAmbos() {
        when(usuarios.findById(10)).thenReturn(Optional.of(apoderado));
        when(usuarios.findById(1)).thenReturn(Optional.of(estudiante));
    }

    private static Vinculo vinculo(int id, EstadoVinculo estado) {
        Vinculo v = new Vinculo();
        v.setId(id);
        v.setApoderadoId(10);
        v.setEstudianteId(1);
        v.setEstado(estado);
        v.setFechaSolicitud(Fixtures.AHORA);
        return v;
    }

    @Test
    void solicitar_creaVinculoPendienteConLosNombres() {
        existenAmbos();
        when(usuarios.findByCorreo("estudiante@mpaz.cl")).thenReturn(Optional.of(estudiante));
        when(vinculos.save(any(Vinculo.class))).thenAnswer(inv -> inv.getArgument(0));

        VinculoResponse r = service.solicitar(10, "Estudiante@mpaz.cl");

        assertEquals(EstadoVinculo.PENDIENTE, r.estado());
        assertEquals("Nombre1 Apellido1", r.estudianteNombre());
        assertEquals("Nombre10 Apellido10", r.apoderadoNombre());
    }

    @Test
    void solicitar_correoDeEstudianteInexistenteEsRechazado() {
        when(usuarios.findByCorreo("nadie@mpaz.cl")).thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class, () -> service.solicitar(10, "nadie@mpaz.cl"));
    }

    @Test
    void vincularDirecto_quedaAprobado() {
        existenAmbos();
        when(vinculos.save(any(Vinculo.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(EstadoVinculo.APROBADO, service.vincularDirecto(10, 1).estado());
    }

    @Test
    void vincular_conRolesIncorrectosEsRechazado() {
        Usuario docente = usuario(2, Rol.DOCENTE, "docente@mpaz.cl", "clave1234");
        when(usuarios.findById(2)).thenReturn(Optional.of(docente));

        assertThrows(ReglaNegocioException.class, () -> service.vincularDirecto(2, 1));
        verify(vinculos, never()).save(any());
    }

    @Test
    void vincular_conEstudianteQueNoEsEstudianteEsRechazado() {
        when(usuarios.findById(10)).thenReturn(Optional.of(apoderado));
        when(usuarios.findById(11)).thenReturn(Optional.of(usuario(11, Rol.APODERADO, "o@mpaz.cl", "clave1234")));

        assertThrows(ReglaNegocioException.class, () -> service.vincularDirecto(10, 11));
    }

    @Test
    void vincular_repetidoEsConflicto() {
        existenAmbos();
        when(vinculos.existsByApoderadoIdAndEstudianteId(10, 1)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> service.vincularDirecto(10, 1));
    }

    @Test
    void aprobar_pendienteQuedaAprobado() {
        Vinculo pendiente = vinculo(4, EstadoVinculo.PENDIENTE);
        when(vinculos.findById(4)).thenReturn(Optional.of(pendiente));
        when(vinculos.save(pendiente)).thenReturn(pendiente);
        existenAmbos();

        apoderado.setActivo(false);

        assertEquals(EstadoVinculo.APROBADO, service.aprobar(4).estado());
        assertTrue(apoderado.isActivo());
        verify(usuarios).save(apoderado);
    }

    @Test
    void tieneSolicitudPendiente_segunLosVinculosPendientes() {
        when(vinculos.findByApoderadoIdAndEstado(10, EstadoVinculo.PENDIENTE))
                .thenReturn(List.of(vinculo(4, EstadoVinculo.PENDIENTE)), List.of());

        assertTrue(service.tieneSolicitudPendiente(10));
        assertFalse(service.tieneSolicitudPendiente(10));
    }

    @Test
    void rechazar_pendienteQuedaRechazado() {
        Vinculo pendiente = vinculo(4, EstadoVinculo.PENDIENTE);
        when(vinculos.findById(4)).thenReturn(Optional.of(pendiente));
        when(vinculos.save(pendiente)).thenReturn(pendiente);
        existenAmbos();

        apoderado.setActivo(false);

        assertEquals(EstadoVinculo.RECHAZADO, service.rechazar(4).estado());
        assertFalse(apoderado.isActivo());
    }

    @Test
    void aprobar_vinculoYaResueltoEsRechazado() {
        when(vinculos.findById(4)).thenReturn(Optional.of(vinculo(4, EstadoVinculo.RECHAZADO)));

        assertThrows(ReglaNegocioException.class, () -> service.aprobar(4));
    }

    @Test
    void eliminar_inexistenteDevuelve404() {
        when(vinculos.findById(4)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(4));
    }

    @Test
    void listar_filtraPorEstadoParaLaBandejaUtp() {
        when(vinculos.findByEstado(EstadoVinculo.PENDIENTE)).thenReturn(List.of(vinculo(4, EstadoVinculo.PENDIENTE)));
        existenAmbos();

        List<VinculoResponse> pendientes = service.listar(EstadoVinculo.PENDIENTE);

        assertEquals(1, pendientes.size());
        assertEquals("estudiante@mpaz.cl", pendientes.get(0).estudianteCorreo());
    }

    @Test
    void estudiantesAprobados_soloDevuelveLosVinculosAprobados() {
        when(usuarios.findById(10)).thenReturn(Optional.of(apoderado));
        when(usuarios.findById(1)).thenReturn(Optional.of(estudiante));
        when(vinculos.findByApoderadoIdAndEstado(10, EstadoVinculo.APROBADO))
                .thenReturn(List.of(vinculo(4, EstadoVinculo.APROBADO)));

        List<UsuarioResponse> lista = service.estudiantesAprobados(10);

        assertEquals(1, lista.size());
        assertEquals(1, lista.get(0).id());
    }

    @Test
    void listarDeApoderado_devuelveSusSolicitudes() {
        existenAmbos();
        when(vinculos.findByApoderadoId(10)).thenReturn(List.of(vinculo(4, EstadoVinculo.PENDIENTE)));

        assertEquals(1, service.listarDeApoderado(10).size());
    }
}
