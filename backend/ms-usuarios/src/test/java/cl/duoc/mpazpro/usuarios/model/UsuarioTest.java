package cl.duoc.mpazpro.usuarios.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class UsuarioTest {

    @ParameterizedTest
    @EnumSource(Rol.class)
    void crear_devuelveLaSubclaseDelRolYTodosEditanPerfil(Rol rol) {
        Usuario usuario = Usuario.crear(rol);

        assertEquals(rol, usuario.getRol());
        assertTrue(usuario.tienePermiso(Permiso.EDITAR_PERFIL));
    }

    @Test
    void crear_usaLaClaseConcretaDeCadaRol() {
        assertInstanceOf(UsuarioUtp.class, Usuario.crear(Rol.UTP));
        assertInstanceOf(UsuarioDocente.class, Usuario.crear(Rol.DOCENTE));
        assertInstanceOf(UsuarioEstudiante.class, Usuario.crear(Rol.ESTUDIANTE));
        assertInstanceOf(UsuarioApoderado.class, Usuario.crear(Rol.APODERADO));
    }

    @Test
    void permisos_sonDistintosSegunElRol() {
        Usuario utp = Usuario.crear(Rol.UTP);
        Usuario docente = Usuario.crear(Rol.DOCENTE);
        Usuario estudiante = Usuario.crear(Rol.ESTUDIANTE);
        Usuario apoderado = Usuario.crear(Rol.APODERADO);

        assertTrue(utp.tienePermiso(Permiso.VALIDAR_VINCULOS));
        assertTrue(utp.tienePermiso(Permiso.GESTIONAR_USUARIOS));
        assertTrue(docente.tienePermiso(Permiso.ASIGNAR_OA));
        assertFalse(docente.tienePermiso(Permiso.GESTIONAR_USUARIOS));
        assertTrue(estudiante.tienePermiso(Permiso.RESOLVER_EVALUACION));
        assertFalse(estudiante.tienePermiso(Permiso.VER_PROGRESO_VINCULADOS));
        assertTrue(apoderado.tienePermiso(Permiso.VER_PROGRESO_VINCULADOS));
        assertFalse(apoderado.tienePermiso(Permiso.RESOLVER_EVALUACION));
    }

    @Test
    void registroPublico_soloEstudianteYApoderado() {
        assertTrue(Rol.ESTUDIANTE.permiteRegistroPublico());
        assertTrue(Rol.APODERADO.permiteRegistroPublico());
        assertFalse(Rol.UTP.permiteRegistroPublico());
        assertFalse(Rol.DOCENTE.permiteRegistroPublico());
    }

    @Test
    void codigo_vigenteSoloSiNoSeUsoYNoVencio() {
        CodigoRecuperacion codigo = new CodigoRecuperacion();
        codigo.setExpiraEn(1_000L);

        assertTrue(codigo.estaVigente(1_000L));
        assertFalse(codigo.estaVigente(1_001L));
        codigo.setUsado(true);
        assertFalse(codigo.estaVigente(500L));
    }
}
