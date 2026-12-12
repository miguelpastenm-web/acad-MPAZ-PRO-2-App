package cl.duoc.mpazpro.resultados.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ClienteVinculosHttpTest {

    private static final String URL = "http://usuarios.test/api/usuarios/4/estudiantes";

    private final Identidad apoderado = new Identidad(4, Rol.APODERADO);
    private MockRestServiceServer servidor;
    private ClienteVinculosHttp cliente;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        cliente = new ClienteVinculosHttp(builder, "http://usuarios.test");
    }

    @Test
    void devuelveLosIdsDeLosEstudiantesVinculadosReenviandoLaIdentidad() {
        servidor.expect(requestTo(URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Usuario-Id", "4"))
                .andExpect(header("X-Rol", "APODERADO"))
                .andRespond(withSuccess("[{\"id\":1,\"nombre\":\"Martina\"},{\"id\":7},{\"nombre\":\"sin id\"}]",
                        MediaType.APPLICATION_JSON));

        assertEquals(Set.of(1, 7), cliente.estudiantesVinculados(apoderado));
        servidor.verify();
    }

    @Test
    void unaRespuestaVaciaEsUnConjuntoVacio() {
        servidor.expect(requestTo(URL)).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(Set.of(), cliente.estudiantesVinculados(apoderado));
    }

    @Test
    void unRechazoDeMsUsuariosEsAccesoDenegado() {
        servidor.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.FORBIDDEN));

        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class,
                () -> cliente.estudiantesVinculados(apoderado));
        assertEquals(ClienteVinculosHttp.VINCULO_NO_VERIFICADO, ex.getMessage());
    }

    @Test
    void unErrorDelServidorEsServicioNoDisponible() {
        servidor.expect(requestTo(URL)).andRespond(withServerError());

        ServicioNoDisponibleException ex = assertThrows(ServicioNoDisponibleException.class,
                () -> cliente.estudiantesVinculados(apoderado));
        assertEquals(ClienteVinculosHttp.SIN_MS_USUARIOS, ex.getMessage());
    }

    @Test
    void sinConexionEsServicioNoDisponible() {
        servidor.expect(requestTo(URL)).andRespond(withException(new IOException("Connection refused")));

        assertThrows(ServicioNoDisponibleException.class, () -> cliente.estudiantesVinculados(apoderado));
    }
}
