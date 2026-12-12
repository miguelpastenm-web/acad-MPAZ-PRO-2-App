package cl.duoc.mpazpro.resultados.seguridad;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Única llamada entre microservicios: para saber si un apoderado puede ver los resultados de un
 * estudiante, ms-resultados pregunta a ms-usuarios (dueño de los vínculos) por
 * GET /api/usuarios/{apoderadoId}/estudiantes, reenviando la identidad del apoderado.
 */
@Component
public class ClienteVinculosHttp implements ClienteVinculos {

    static final String SIN_MS_USUARIOS =
            "No se pudo verificar el vínculo con ms-usuarios. Revisa que esté encendido";
    static final String VINCULO_NO_VERIFICADO = "No se pudo verificar el vínculo del apoderado";

    private final RestClient cliente;

    public ClienteVinculosHttp(RestClient.Builder builder,
                               @Value("${mpaz.usuarios.url:http://localhost:9083}") String urlUsuarios) {
        this.cliente = builder.baseUrl(urlUsuarios).build();
    }

    @Override
    public Set<Integer> estudiantesVinculados(Identidad apoderado) {
        try {
            List<Map<String, Object>> estudiantes = cliente.get()
                    .uri("/api/usuarios/{id}/estudiantes", apoderado.usuarioId())
                    .header(Identidad.CABECERA_ID, String.valueOf(apoderado.usuarioId()))
                    .header(Identidad.CABECERA_ROL, apoderado.rol().name())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            if (estudiantes == null) {
                return Set.of();
            }
            return estudiantes.stream()
                    .map(e -> e.get("id"))
                    .filter(Objects::nonNull)
                    .map(id -> ((Number) id).intValue())
                    .collect(Collectors.toSet());
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().is4xxClientError()) {
                throw new AccesoDenegadoException(VINCULO_NO_VERIFICADO);
            }
            throw new ServicioNoDisponibleException(SIN_MS_USUARIOS);
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException(SIN_MS_USUARIOS);
        }
    }
}
