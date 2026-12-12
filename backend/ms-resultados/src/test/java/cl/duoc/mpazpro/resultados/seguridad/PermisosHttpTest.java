package cl.duoc.mpazpro.resultados.seguridad;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mpazpro.resultados.controller.ResultadoController;
import cl.duoc.mpazpro.resultados.exception.ManejadorErrores;
import cl.duoc.mpazpro.resultados.model.Resultado;
import cl.duoc.mpazpro.resultados.service.ResultadoService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Comprueba el control de permisos de punta a punta en la capa HTTP (interceptor + manejador de errores). */
class PermisosHttpTest {

    private final ResultadoService service = mock(ResultadoService.class);
    private final ClienteVinculos vinculos = mock(ClienteVinculos.class);
    private MockMvc mvc;

    private static String resultado(int estudianteId) {
        return "{\"estudianteFicticioId\":" + estudianteId
                + ",\"oaId\":7,\"puntaje\":100,\"intentosUsados\":1,\"fechaRegistro\":1765000000000}";
    }

    @BeforeEach
    void preparar() {
        ReglasAcceso reglas = new ReglasAcceso(vinculos);
        mvc = MockMvcBuilders.standaloneSetup(new ResultadoController(service, reglas))
                .addMappedInterceptors(new String[] {"/api/**"}, new PermisosInterceptor(reglas))
                .setControllerAdvice(new ManejadorErrores())
                .build();
    }

    @Test
    void sinCabecerasResponde401() throws Exception {
        mvc.perform(get("/api/resultados").param("estudianteId", "1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Falta identificar al usuario"));
    }

    @Test
    void elEstudianteRegistraSuResultado() throws Exception {
        when(service.crear(any())).thenReturn(new Resultado());

        mvc.perform(post("/api/resultados").header("X-Usuario-Id", "1").header("X-Rol", "ESTUDIANTE")
                        .contentType(MediaType.APPLICATION_JSON).content(resultado(1)))
                .andExpect(status().isCreated());
    }

    @Test
    void elEstudianteNoRegistraResultadosDeOtro() throws Exception {
        mvc.perform(post("/api/resultados").header("X-Usuario-Id", "1").header("X-Rol", "ESTUDIANTE")
                        .contentType(MediaType.APPLICATION_JSON).content(resultado(2)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.mensaje").value(ReglasAcceso.REGISTRO_AJENO));
        verify(service, never()).crear(any());
    }

    @Test
    void elApoderadoVeElProgresoDeSuEstudianteVinculado() throws Exception {
        when(vinculos.estudiantesVinculados(any())).thenReturn(Set.of(1));
        when(service.listar(1, null)).thenReturn(List.of());

        mvc.perform(get("/api/resultados").param("estudianteId", "1")
                        .header("X-Usuario-Id", "4").header("X-Rol", "APODERADO"))
                .andExpect(status().isOk());
    }

    @Test
    void elApoderadoNoVeAUnEstudianteNoVinculado() throws Exception {
        when(vinculos.estudiantesVinculados(any())).thenReturn(Set.of(1));

        mvc.perform(get("/api/resultados").param("estudianteId", "2")
                        .header("X-Usuario-Id", "4").header("X-Rol", "APODERADO"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(ReglasAcceso.NO_VINCULADO));
        verify(service, never()).listar(any(), any());
    }

    @Test
    void sinMsUsuariosResponde503() throws Exception {
        when(vinculos.estudiantesVinculados(any()))
                .thenThrow(new ServicioNoDisponibleException(ClienteVinculosHttp.SIN_MS_USUARIOS));

        mvc.perform(get("/api/resultados/aprobacion").param("estudianteId", "1").param("oaId", "7")
                        .header("X-Usuario-Id", "4").header("X-Rol", "APODERADO"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.mensaje").value(ClienteVinculosHttp.SIN_MS_USUARIOS));
    }
}
