package cl.duoc.mpazpro.contenidos.seguridad;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mpazpro.contenidos.controller.ObjetivoController;
import cl.duoc.mpazpro.contenidos.exception.ManejadorErrores;
import cl.duoc.mpazpro.contenidos.model.Objetivo;
import cl.duoc.mpazpro.contenidos.service.ObjetivoService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Comprueba el control de permisos de punta a punta en la capa HTTP (interceptor + manejador de errores). */
class PermisosHttpTest {

    private static final String OBJETIVO =
            "{\"asignaturaId\":3,\"codigoMineduc\":\"CN02 OA 04\",\"descripcion\":\"Agua\",\"autorizado\":true}";

    private final ObjetivoService service = mock(ObjetivoService.class);
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(new ObjetivoController(service))
                .addMappedInterceptors(new String[] {"/api/**"}, new PermisosInterceptor(new ReglasAcceso()))
                .setControllerAdvice(new ManejadorErrores())
                .build();
    }

    @Test
    void sinCabecerasResponde401() throws Exception {
        mvc.perform(get("/api/objetivos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").value("Falta identificar al usuario"));
    }

    @Test
    void elEstudianteLeeElCatalogo() throws Exception {
        when(service.listar()).thenReturn(List.of());

        mvc.perform(get("/api/objetivos").header("X-Usuario-Id", "1").header("X-Rol", "ESTUDIANTE"))
                .andExpect(status().isOk());
    }

    @Test
    void elEstudianteNoCreaObjetivos() throws Exception {
        mvc.perform(post("/api/objetivos").header("X-Usuario-Id", "1").header("X-Rol", "ESTUDIANTE")
                        .contentType(MediaType.APPLICATION_JSON).content(OBJETIVO))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.mensaje").value(ReglasAcceso.SOLO_UTP));
        verify(service, never()).crear(any());
    }

    @Test
    void laUtpCreaObjetivos() throws Exception {
        when(service.crear(any())).thenReturn(new Objetivo());

        mvc.perform(post("/api/objetivos").header("X-Usuario-Id", "3").header("X-Rol", "UTP")
                        .contentType(MediaType.APPLICATION_JSON).content(OBJETIVO))
                .andExpect(status().isCreated());
    }
}
