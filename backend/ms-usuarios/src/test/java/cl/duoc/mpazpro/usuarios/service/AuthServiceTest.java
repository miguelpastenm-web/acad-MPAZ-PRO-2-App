package cl.duoc.mpazpro.usuarios.service;

import static cl.duoc.mpazpro.usuarios.service.Fixtures.AHORA;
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

import cl.duoc.mpazpro.usuarios.dto.LoginRequest;
import cl.duoc.mpazpro.usuarios.dto.RecuperarResponse;
import cl.duoc.mpazpro.usuarios.dto.RegistroRequest;
import cl.duoc.mpazpro.usuarios.dto.RestablecerRequest;
import cl.duoc.mpazpro.usuarios.dto.UsuarioResponse;
import cl.duoc.mpazpro.usuarios.exception.ConflictoException;
import cl.duoc.mpazpro.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.mpazpro.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.mpazpro.usuarios.exception.ReglaNegocioException;
import cl.duoc.mpazpro.usuarios.model.CodigoRecuperacion;
import cl.duoc.mpazpro.usuarios.model.Rol;
import cl.duoc.mpazpro.usuarios.model.Usuario;
import cl.duoc.mpazpro.usuarios.repository.CodigoRecuperacionRepository;
import cl.duoc.mpazpro.usuarios.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private CodigoRecuperacionRepository codigos;
    @Mock
    private VinculoService vinculoService;

    private AuthService service;

    @BeforeEach
    void preparar() {
        UsuarioService usuarioService = new UsuarioService(usuarios, ENCODER, RELOJ);
        service = new AuthService(usuarios, codigos, usuarioService, vinculoService, ENCODER, RELOJ, 10);
    }

    private void guardarDevuelveConId() {
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(7);
            return u;
        });
    }

    @Test
    void registrar_apoderadoQuedaInactivoConHashYSolicitudPendiente() {
        guardarDevuelveConId();

        UsuarioResponse creado = service.registrar(new RegistroRequest("Jorge", "Rojas",
                "  Jorge@Mpaz.CL ", "clave1234", Rol.APODERADO, "estudiante@mpaz.cl"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios, org.mockito.Mockito.atLeastOnce()).save(guardado.capture());
        assertEquals("jorge@mpaz.cl", guardado.getValue().getCorreo());
        assertTrue(ENCODER.matches("clave1234", guardado.getValue().getPasswordHash()));
        assertEquals(Rol.APODERADO, creado.rol());
        assertFalse(creado.activo());
        verify(vinculoService).solicitar(7, "estudiante@mpaz.cl");
    }

    @Test
    void registrar_apoderadoSinCorreoDeEstudianteEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> service.registrar(new RegistroRequest(
                "Jorge", "Rojas", "jorge@mpaz.cl", "clave1234", Rol.APODERADO, " ")));
        verify(usuarios, never()).save(any());
    }

    @Test
    void registrar_noPermiteCrearseComoUtpDocenteOEstudiante() {
        assertThrows(ReglaNegocioException.class, () -> service.registrar(new RegistroRequest(
                "X", "Y", "x@mpaz.cl", "clave1234", Rol.ESTUDIANTE, null)));
        assertThrows(ReglaNegocioException.class, () -> service.registrar(new RegistroRequest(
                "X", "Y", "x@mpaz.cl", "clave1234", Rol.UTP, null)));
        assertThrows(ReglaNegocioException.class, () -> service.registrar(new RegistroRequest(
                "X", "Y", "x@mpaz.cl", "clave1234", Rol.DOCENTE, null)));
    }

    @Test
    void registrar_correoRepetidoDevuelveConflicto() {
        when(usuarios.existsByCorreo("ana@mpaz.cl")).thenReturn(true);

        ConflictoException ex = assertThrows(ConflictoException.class, () -> service.registrar(
                new RegistroRequest("Ana", "Pérez", "ana@mpaz.cl", "clave1234", Rol.APODERADO, "e@mpaz.cl")));
        assertEquals(HttpStatus.CONFLICT, ex.estado());
    }

    @Test
    void login_correctoDevuelveUsuarioConPermisos() {
        when(usuarios.findByCorreo("utp@mpaz.cl"))
                .thenReturn(Optional.of(usuario(3, Rol.UTP, "utp@mpaz.cl", "Mpaz2026")));

        UsuarioResponse respuesta = service.login(new LoginRequest("UTP@mpaz.cl", "Mpaz2026"));

        assertEquals(3, respuesta.id());
        assertEquals(Rol.UTP, respuesta.rol());
        assertTrue(respuesta.permisos().contains(cl.duoc.mpazpro.usuarios.model.Permiso.VALIDAR_VINCULOS));
    }

    @Test
    void login_contrasenaIncorrectaDevuelve401() {
        when(usuarios.findByCorreo("utp@mpaz.cl"))
                .thenReturn(Optional.of(usuario(3, Rol.UTP, "utp@mpaz.cl", "Mpaz2026")));

        CredencialesInvalidasException ex = assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("utp@mpaz.cl", "otra1234")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.estado());
    }

    @Test
    void login_correoInexistenteDevuelveElMismoMensaje() {
        when(usuarios.findByCorreo("nadie@mpaz.cl")).thenReturn(Optional.empty());

        CredencialesInvalidasException ex = assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("nadie@mpaz.cl", "clave1234")));
        assertEquals(AuthService.CREDENCIALES_INVALIDAS, ex.getMessage());
    }

    @Test
    void login_cuentaDesactivadaEsRechazada() {
        Usuario inactivo = usuario(3, Rol.DOCENTE, "docente@mpaz.cl", "Mpaz2026");
        inactivo.setActivo(false);
        when(usuarios.findByCorreo("docente@mpaz.cl")).thenReturn(Optional.of(inactivo));

        assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("docente@mpaz.cl", "Mpaz2026")));
    }

    @Test
    void login_apoderadoConSolicitudPendienteRecibeMensajeClaro() {
        Usuario pendiente = usuario(8, Rol.APODERADO, "luis@mpaz.cl", "clave1234");
        pendiente.setActivo(false);
        when(usuarios.findByCorreo("luis@mpaz.cl")).thenReturn(Optional.of(pendiente));
        when(vinculoService.tieneSolicitudPendiente(8)).thenReturn(true);

        CredencialesInvalidasException ex = assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("luis@mpaz.cl", "clave1234")));
        assertTrue(ex.getMessage().contains("pendiente"));
    }

    @Test
    void recuperar_generaCodigoDeSeisDigitosQueVenceEnDiezMinutos() {
        when(usuarios.findByCorreo("ana@mpaz.cl"))
                .thenReturn(Optional.of(usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234")));

        RecuperarResponse respuesta = service.recuperar("ana@mpaz.cl");

        ArgumentCaptor<CodigoRecuperacion> guardado = ArgumentCaptor.forClass(CodigoRecuperacion.class);
        verify(codigos).save(guardado.capture());
        assertTrue(respuesta.codigo().matches("\\d{6}"));
        assertEquals(respuesta.codigo(), guardado.getValue().getCodigo());
        assertEquals(AHORA + 600_000L, guardado.getValue().getExpiraEn());
        assertEquals(10, respuesta.minutosVigencia());
    }

    @Test
    void recuperar_correoInexistenteDevuelve404() {
        when(usuarios.findByCorreo("nadie@mpaz.cl")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.recuperar("nadie@mpaz.cl"));
    }

    @Test
    void restablecer_conCodigoVigenteCambiaContrasenaYMarcaElCodigo() {
        Usuario ana = usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234");
        CodigoRecuperacion codigo = codigo(AHORA + 1_000L, false);
        when(usuarios.findByCorreo("ana@mpaz.cl")).thenReturn(Optional.of(ana));
        when(codigos.findFirstByUsuarioIdAndCodigoOrderByIdDesc(5, "123456")).thenReturn(Optional.of(codigo));

        service.restablecer(new RestablecerRequest("ana@mpaz.cl", "123456", "nueva5678"));

        assertTrue(codigo.isUsado());
        assertTrue(ENCODER.matches("nueva5678", ana.getPasswordHash()));
        verify(usuarios).save(ana);
    }

    @Test
    void restablecer_codigoVencidoEsRechazado() {
        when(usuarios.findByCorreo("ana@mpaz.cl"))
                .thenReturn(Optional.of(usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234")));
        when(codigos.findFirstByUsuarioIdAndCodigoOrderByIdDesc(5, "123456"))
                .thenReturn(Optional.of(codigo(AHORA - 1L, false)));

        assertThrows(ReglaNegocioException.class, () -> service.restablecer(
                new RestablecerRequest("ana@mpaz.cl", "123456", "nueva5678")));
        verify(usuarios, never()).save(any());
    }

    @Test
    void restablecer_codigoYaUsadoEsRechazado() {
        when(usuarios.findByCorreo("ana@mpaz.cl"))
                .thenReturn(Optional.of(usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234")));
        when(codigos.findFirstByUsuarioIdAndCodigoOrderByIdDesc(5, "123456"))
                .thenReturn(Optional.of(codigo(AHORA + 1_000L, true)));

        assertThrows(ReglaNegocioException.class, () -> service.restablecer(
                new RestablecerRequest("ana@mpaz.cl", "123456", "nueva5678")));
    }

    @Test
    void restablecer_codigoInexistenteEsRechazado() {
        when(usuarios.findByCorreo("ana@mpaz.cl"))
                .thenReturn(Optional.of(usuario(5, Rol.ESTUDIANTE, "ana@mpaz.cl", "clave1234")));
        when(codigos.findFirstByUsuarioIdAndCodigoOrderByIdDesc(5, "000000")).thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class, () -> service.restablecer(
                new RestablecerRequest("ana@mpaz.cl", "000000", "nueva5678")));
    }

    private static CodigoRecuperacion codigo(long expiraEn, boolean usado) {
        CodigoRecuperacion codigo = new CodigoRecuperacion();
        codigo.setUsuarioId(5);
        codigo.setCodigo("123456");
        codigo.setExpiraEn(expiraEn);
        codigo.setUsado(usado);
        return codigo;
    }
}
