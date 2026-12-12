package cl.duoc.mpazpro.usuarios.seguridad;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cl.duoc.mpazpro.usuarios.model.Rol;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ReglasAccesoTest {

    private final ReglasAcceso reglas = new ReglasAcceso();
    private final Identidad utp = new Identidad(3, Rol.UTP);
    private final Identidad apoderado = new Identidad(4, Rol.APODERADO);

    private void permitido(String metodo, String ruta, Identidad identidad) {
        assertDoesNotThrow(() -> reglas.verificar(metodo, ruta, p -> null, identidad));
    }

    private String denegado(String metodo, String ruta, Identidad identidad) {
        return assertThrows(AccesoDenegadoException.class,
                () -> reglas.verificar(metodo, ruta, p -> null, identidad)).getMessage();
    }

    @Test
    void loginRegistroYRecuperacionSonPublicos() {
        assertTrue(reglas.esPublica("POST", "/api/auth/login"));
        assertTrue(reglas.esPublica("POST", "/api/auth/registro"));
        assertTrue(reglas.esPublica("POST", "/api/auth/recuperar"));
        assertTrue(reglas.esPublica("POST", "/api/auth"));
        assertFalse(reglas.esPublica("GET", "/api/usuarios"));
        assertFalse(reglas.esPublica("GET", "/api/authx"));
    }

    @ParameterizedTest
    @CsvSource({"GET,/api/usuarios", "POST,/api/usuarios", "DELETE,/api/usuarios/9", "PUT,/api/usuarios/9/activar",
            "GET,/api/vinculos", "PUT,/api/vinculos/5/aprobar", "PUT,/api/vinculos/5/rechazar", "DELETE,/api/vinculos/5",
            "POST,/api/usuarios/4/estudiantes/1", "GET,/api/otra"})
    void laGestionDeCuentasYLaBandejaSonDeLaUtp(String metodo, String ruta) {
        permitido(metodo, ruta, utp);
        for (Rol rol : new Rol[] {Rol.DOCENTE, Rol.ESTUDIANTE, Rol.APODERADO}) {
            assertEquals(ReglasAcceso.SOLO_UTP, denegado(metodo, ruta, new Identidad(9, rol)));
        }
    }

    @ParameterizedTest
    @EnumSource(Rol.class)
    void cadaUsuarioEditaSuPerfilYSuContrasena(Rol rol) {
        Identidad propio = new Identidad(7, rol);

        permitido("PUT", "/api/usuarios/7", propio);
        permitido("PUT", "/api/usuarios/7/password", propio);
        permitido("GET", "/api/usuarios/7", propio);
        assertEquals(ReglasAcceso.SOLO_PROPIO, denegado("PUT", "/api/usuarios/8", propio));
        assertEquals(ReglasAcceso.SOLO_PROPIO, denegado("PUT", "/api/usuarios/8/password", propio));
    }

    @Test
    void niLaUtpEditaElPerfilDeOtro() {
        assertEquals(ReglasAcceso.SOLO_PROPIO, denegado("PUT", "/api/usuarios/1", utp));
        assertEquals(ReglasAcceso.SOLO_PROPIO, denegado("PUT", "/api/usuarios/1/password", utp));
        permitido("GET", "/api/usuarios/1", utp);
    }

    @Test
    void elApoderadoVeYSolicitaSoloSusVinculos() {
        permitido("GET", "/api/usuarios/4/vinculos", apoderado);
        permitido("POST", "/api/usuarios/4/vinculos", apoderado);
        permitido("GET", "/api/usuarios/4/estudiantes/", apoderado);
        assertEquals(ReglasAcceso.PROPIO_O_UTP, denegado("GET", "/api/usuarios/5/vinculos", apoderado));
        assertEquals(ReglasAcceso.PROPIO_O_UTP, denegado("POST", "/api/usuarios/5/vinculos", apoderado));
        assertEquals(ReglasAcceso.PROPIO_O_UTP, denegado("GET", "/api/usuarios/5/estudiantes", apoderado));
        assertEquals(ReglasAcceso.PROPIO_O_UTP, denegado("GET", "/api/usuarios/5", apoderado));
    }

    @Test
    void laUtpVeLosVinculosDeCualquierApoderado() {
        permitido("GET", "/api/usuarios/4/vinculos", utp);
        permitido("GET", "/api/usuarios/4/estudiantes", utp);
    }

    @Test
    void elEstudianteNoVeLosVinculosDeUnApoderado() {
        assertEquals(ReglasAcceso.PROPIO_O_UTP,
                denegado("GET", "/api/usuarios/4/estudiantes", new Identidad(1, Rol.ESTUDIANTE)));
    }
}
