package cl.duoc.mpazpro.resultados.seguridad;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ReglasAccesoTest {

    private final ClienteVinculos vinculos = mock(ClienteVinculos.class);
    private final ReglasAcceso reglas = new ReglasAcceso(vinculos);

    private final Identidad estudiante = new Identidad(1, Rol.ESTUDIANTE);
    private final Identidad apoderado = new Identidad(4, Rol.APODERADO);

    private static Function<String, String> estudianteId(String valor) {
        Map<String, String> parametros = valor == null ? Map.of() : Map.of("estudianteId", valor);
        return parametros::get;
    }

    private String mensaje(Runnable accion) {
        return assertThrows(AccesoDenegadoException.class, accion::run).getMessage();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/resultados", "/api/resultados/aprobacion", "/api/resultados/"})
    void docenteYUtpLeenResultadosDeCualquierEstudiante(String ruta) {
        assertDoesNotThrow(() -> reglas.verificar("GET", ruta, estudianteId("9"), new Identidad(2, Rol.DOCENTE)));
        assertDoesNotThrow(() -> reglas.verificar("GET", ruta, estudianteId(null), new Identidad(3, Rol.UTP)));
        assertFalse(reglas.esPublica("GET", ruta));
    }

    @Test
    void elEstudianteSoloLeeLosPropios() {
        assertDoesNotThrow(() -> reglas.verificar("GET", "/api/resultados", estudianteId("1"), estudiante));
        assertDoesNotThrow(() -> reglas.verificar("GET", "/api/resultados/aprobacion", estudianteId("1"), estudiante));

        assertEquals(ReglasAcceso.SOLO_PROPIOS,
                mensaje(() -> reglas.verificar("GET", "/api/resultados", estudianteId("2"), estudiante)));
        assertEquals(ReglasAcceso.SOLO_PROPIOS,
                mensaje(() -> reglas.verificar("GET", "/api/resultados", estudianteId(null), estudiante)));
        assertEquals(ReglasAcceso.SOLO_PROPIOS,
                mensaje(() -> reglas.verificar("GET", "/api/resultados", estudianteId("uno"), estudiante)));
    }

    @Test
    void elApoderadoLeeSoloAEstudiantesVinculados() {
        when(vinculos.estudiantesVinculados(apoderado)).thenReturn(Set.of(1));

        assertDoesNotThrow(() -> reglas.verificar("GET", "/api/resultados", estudianteId("1"), apoderado));
        assertDoesNotThrow(() -> reglas.verificar("GET", "/api/resultados/aprobacion", estudianteId(" 1 "), apoderado));
        assertEquals(ReglasAcceso.NO_VINCULADO,
                mensaje(() -> reglas.verificar("GET", "/api/resultados", estudianteId("2"), apoderado)));
    }

    @Test
    void elApoderadoSinEstudianteIndicadoNoConsultaAMsUsuarios() {
        assertEquals(ReglasAcceso.NO_VINCULADO,
                mensaje(() -> reglas.verificar("GET", "/api/resultados", estudianteId(null), apoderado)));
        verify(vinculos, never()).estudiantesVinculados(any());
    }

    @Test
    void siMsUsuariosNoRespondeElErrorSePropaga() {
        when(vinculos.estudiantesVinculados(apoderado)).thenThrow(new ServicioNoDisponibleException("sin ms-usuarios"));

        assertThrows(ServicioNoDisponibleException.class,
                () -> reglas.verificar("GET", "/api/resultados", estudianteId("1"), apoderado));
    }

    @ParameterizedTest
    @CsvSource({"GET,/api/resultados/5", "PUT,/api/resultados/5", "DELETE,/api/resultados/5"})
    void obtenerEditarYEliminarPorIdEsDeDocenteYUtp(String metodo, String ruta) {
        assertDoesNotThrow(() -> reglas.verificar(metodo, ruta, estudianteId(null), new Identidad(2, Rol.DOCENTE)));
        assertDoesNotThrow(() -> reglas.verificar(metodo, ruta, estudianteId(null), new Identidad(3, Rol.UTP)));
        assertEquals(ReglasAcceso.SOLO_DOCENTE_UTP,
                mensaje(() -> reglas.verificar(metodo, ruta, estudianteId(null), estudiante)));
        assertEquals(ReglasAcceso.SOLO_DOCENTE_UTP,
                mensaje(() -> reglas.verificar(metodo, ruta, estudianteId(null), apoderado)));
    }

    @Test
    void soloElEstudianteRegistraResultados() {
        assertDoesNotThrow(() -> reglas.verificar("POST", "/api/resultados", estudianteId(null), estudiante));
        assertEquals(ReglasAcceso.SOLO_ESTUDIANTE,
                mensaje(() -> reglas.verificar("POST", "/api/resultados", estudianteId(null), new Identidad(2, Rol.DOCENTE))));
        assertEquals(ReglasAcceso.SOLO_ESTUDIANTE,
                mensaje(() -> reglas.verificar("post", "/api/resultados", estudianteId(null), apoderado)));
    }

    @Test
    void elEstudianteSoloRegistraASuNombre() {
        assertDoesNotThrow(() -> reglas.verificarResultadoPropio(estudiante, 1));
        assertEquals(ReglasAcceso.REGISTRO_AJENO, mensaje(() -> reglas.verificarResultadoPropio(estudiante, 2)));
        assertEquals(ReglasAcceso.REGISTRO_AJENO, mensaje(() -> reglas.verificarResultadoPropio(estudiante, null)));
        assertDoesNotThrow(() -> reglas.verificarResultadoPropio(new Identidad(2, Rol.DOCENTE), 9));
        assertDoesNotThrow(() -> reglas.verificarResultadoPropio(null, 9));
    }
}
