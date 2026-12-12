package cl.duoc.mpazpro.usuarios.seguridad;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mpazpro.usuarios.controller.AuthController;
import cl.duoc.mpazpro.usuarios.controller.UsuarioController;
import cl.duoc.mpazpro.usuarios.controller.VinculoController;
import cl.duoc.mpazpro.usuarios.dto.UsuarioResponse;
import cl.duoc.mpazpro.usuarios.exception.ManejadorErrores;
import cl.duoc.mpazpro.usuarios.model.Rol;
import cl.duoc.mpazpro.usuarios.service.AuthService;
import cl.duoc.mpazpro.usuarios.service.UsuarioService;
import cl.duoc.mpazpro.usuarios.service.VinculoService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Comprueba el control de permisos de punta a punta en la capa HTTP (interceptor + manejador de errores). */
class PermisosHttpTest {

    private final AuthService auth = mock(AuthService.class);
    private final UsuarioService usuarios = mock(UsuarioService.class);
    private final VinculoService vinculos = mock(VinculoService.class);
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(
                        new AuthController(auth), new UsuarioController(usuarios), new VinculoController(vinculos))
                .addMappedInterceptors(new String[] {"/api/**"}, new PermisosInterceptor(new ReglasAcceso()))
                .setControllerAdvice(new ManejadorErrores())
                .build();
    }

    @Test
    void elLoginEsPublico() throws Exception {
        when(auth.login(any())).thenReturn(new UsuarioResponse(3, "Patricia", "Soto", "utp@mpaz.cl",
                Rol.UTP, true, Set.of()));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"utp@mpaz.cl\",\"password\":\"Mpaz2026\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void sinCabecerasResponde401() throws Exception {
        mvc.perform(get("/api/vinculos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").value("Falta identificar al usuario"));
    }

    @Test
    void laUtpVeLaBandeja() throws Exception {
        when(vinculos.listar(any())).thenReturn(List.of());

        mvc.perform(get("/api/vinculos").param("estado", "PENDIENTE").header("X-Usuario-Id", "3").header("X-Rol", "UTP"))
                .andExpect(status().isOk());
    }

    @Test
    void elDocenteNoApruebaVinculos() throws Exception {
        mvc.perform(put("/api/vinculos/5/aprobar").header("X-Usuario-Id", "2").header("X-Rol", "DOCENTE"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.mensaje").value(ReglasAcceso.SOLO_UTP));
        verify(vinculos, never()).aprobar(any());
    }

    @Test
    void nadieCambiaLaContrasenaDeOtro() throws Exception {
        mvc.perform(put("/api/usuarios/1/password").header("X-Usuario-Id", "4").header("X-Rol", "APODERADO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"passwordActual\":\"Mpaz2026\",\"passwordNueva\":\"nueva1234\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(ReglasAcceso.SOLO_PROPIO));
        verify(usuarios, never()).cambiarPassword(any(), any());
    }

    @Test
    void elApoderadoVeSusEstudiantesVinculados() throws Exception {
        when(vinculos.estudiantesAprobados(4)).thenReturn(List.of());

        mvc.perform(get("/api/usuarios/4/estudiantes").header("X-Usuario-Id", "4").header("X-Rol", "APODERADO"))
                .andExpect(status().isOk());
    }
}
