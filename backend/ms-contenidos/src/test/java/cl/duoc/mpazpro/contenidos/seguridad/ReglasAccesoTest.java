package cl.duoc.mpazpro.contenidos.seguridad;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ReglasAccesoTest {

    private final ReglasAcceso reglas = new ReglasAcceso();

    @ParameterizedTest
    @EnumSource(Rol.class)
    void todosLosRolesLeenElCatalogo(Rol rol) {
        Identidad identidad = new Identidad(1, rol);

        assertDoesNotThrow(() -> reglas.verificar("GET", "/api/objetivos", p -> null, identidad));
        assertDoesNotThrow(() -> reglas.verificar("GET", "/api/actividades", p -> "4", identidad));
        assertFalse(reglas.esPublica("GET", "/api/objetivos"));
    }

    @ParameterizedTest
    @CsvSource({"POST,/api/objetivos", "PUT,/api/objetivos/3", "DELETE,/api/objetivos/3",
            "POST,/api/actividades", "PUT,/api/actividades/9", "DELETE,/api/actividades/9"})
    void laUtpModificaElCatalogo(String metodo, String ruta) {
        assertDoesNotThrow(() -> reglas.verificar(metodo, ruta, p -> null, new Identidad(3, Rol.UTP)));
    }

    @ParameterizedTest
    @CsvSource({"POST,/api/objetivos,DOCENTE", "PUT,/api/objetivos/3,ESTUDIANTE", "DELETE,/api/objetivos/3,APODERADO",
            "POST,/api/actividades,ESTUDIANTE", "PUT,/api/actividades/9,DOCENTE", "DELETE,/api/actividades/9,DOCENTE"})
    void otrosRolesNoModificanElCatalogo(String metodo, String ruta, Rol rol) {
        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class,
                () -> reglas.verificar(metodo, ruta, p -> null, new Identidad(2, rol)));

        assertEquals(ReglasAcceso.SOLO_UTP, ex.getMessage());
    }
}
