package cl.duoc.mpazpro.usuarios.service;

import static cl.duoc.mpazpro.usuarios.service.Fixtures.ENCODER;
import static cl.duoc.mpazpro.usuarios.service.Fixtures.RELOJ;
import static cl.duoc.mpazpro.usuarios.service.Fixtures.usuario;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    private UsuarioService service;

    @BeforeEach
    void preparar() {
        service = new UsuarioService(repository, ENCODER, RELOJ);
    }

    @Test
    void listar_filtraPorRol() {
        when(repository.findAll()).thenReturn(List.of(
                usuario(1, Rol.ESTUDIANTE, "e@mpaz.cl", "clave1234"),
                usuario(2, Rol.DOCENTE, "d@mpaz.cl", "clave1234")));

        assertEquals(2, service.listar(null).size());
        List<UsuarioResponse> docentes = service.listar(Rol.DOCENTE);
        assertEquals(1, docentes.size());
        assertEquals(2, docentes.get(0).id());
    }

    @Test
    void obtener_inexistenteDevuelve404() {
        when(repository.findById(99)).thenReturn(Optional.empty());

        RecursoNoEncontradoException ex = assertThrows(RecursoNoEncontradoException.class,
                () -> service.obtener(99));
        assertEquals(HttpStatus.NOT_FOUND, ex.estado());
    }

    @Test
    void crear_utpPuedeCrearDocente() {
        when(repository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse creado = service.crear(new UsuarioRequest("Carolina", "Muñoz",
                "docente2@mpaz.cl", "clave1234", Rol.DOCENTE));

        assertEquals(Rol.DOCENTE, creado.rol());
        assertTrue(creado.activo());
    }

    @Test
    void actualizarPerfil_cambiaDatosYNormalizaCorreo() {
        Usuario ana = usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234");
        when(repository.findById(5)).thenReturn(Optional.of(ana));
        when(repository.existsByCorreo("ana.perez@mpaz.cl")).thenReturn(false);
        when(repository.save(ana)).thenReturn(ana);

        UsuarioResponse r = service.actualizarPerfil(5, new PerfilRequest(" Ana ", "Pérez", "Ana.Perez@mpaz.cl"));

        assertEquals("Ana", r.nombre());
        assertEquals("ana.perez@mpaz.cl", r.correo());
    }

    @Test
    void actualizarPerfil_mantenerElMismoCorreoNoEsConflicto() {
        Usuario ana = usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234");
        when(repository.findById(5)).thenReturn(Optional.of(ana));
        when(repository.save(ana)).thenReturn(ana);

        service.actualizarPerfil(5, new PerfilRequest("Ana", "Soto", "ana@mpaz.cl"));

        verify(repository, never()).existsByCorreo(any());
    }

    @Test
    void actualizarPerfil_correoDeOtraCuentaEsConflicto() {
        when(repository.findById(5)).thenReturn(Optional.of(usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234")));
        when(repository.existsByCorreo("utp@mpaz.cl")).thenReturn(true);

        assertThrows(ConflictoException.class,
                () -> service.actualizarPerfil(5, new PerfilRequest("Ana", "Soto", "utp@mpaz.cl")));
    }

    @Test
    void cambiarPassword_conLaActualCorrecta() {
        Usuario ana = usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234");
        when(repository.findById(5)).thenReturn(Optional.of(ana));

        service.cambiarPassword(5, new CambioPasswordRequest("clave1234", "nueva5678"));

        assertTrue(ENCODER.matches("nueva5678", ana.getPasswordHash()));
        verify(repository).save(ana);
    }

    @Test
    void cambiarPassword_conLaActualIncorrectaEsRechazado() {
        when(repository.findById(5)).thenReturn(Optional.of(usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234")));

        assertThrows(CredencialesInvalidasException.class,
                () -> service.cambiarPassword(5, new CambioPasswordRequest("mala1234", "nueva5678")));
        verify(repository, never()).save(any());
    }

    @Test
    void desactivarYReactivar_cambianElEstadoDeLaCuenta() {
        Usuario ana = usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234");
        when(repository.findById(5)).thenReturn(Optional.of(ana));
        when(repository.save(ana)).thenReturn(ana);

        service.desactivar(5);
        assertFalse(ana.isActivo());
        assertTrue(service.reactivar(5).activo());
    }
}
