package cl.duoc.mpazpro.resultados.seguridad;

import java.util.function.Function;
import org.springframework.stereotype.Component;

/**
 * Quién puede llamar a qué en ms-resultados:
 * <ul>
 *   <li>Listar resultados y consultar la aprobación de un estudiante: docente y UTP, cualquier
 *   estudiante; el estudiante, solo los propios; el apoderado, solo de un estudiante vinculado.</li>
 *   <li>Obtener, editar o eliminar un resultado por id: docente y UTP.</li>
 *   <li>Registrar un resultado: solo el estudiante, y solo a su nombre (lo revisa el controlador
 *   con {@link #verificarResultadoPropio}).</li>
 * </ul>
 */
@Component
public class ReglasAcceso {

    static final String SOLO_PROPIOS = "Solo puedes ver tus propios resultados";
    static final String NO_VINCULADO = "Ese estudiante no está vinculado a tu cuenta";
    static final String SOLO_ESTUDIANTE = "Solo el estudiante registra sus resultados";
    static final String REGISTRO_AJENO = "Solo puedes registrar tus propios resultados";
    static final String SOLO_DOCENTE_UTP = "Solo el docente o la UTP pueden administrar resultados";

    private static final String BASE = "/api/resultados";

    private final ClienteVinculos vinculos;

    public ReglasAcceso(ClienteVinculos vinculos) {
        this.vinculos = vinculos;
    }

    public boolean esPublica(String metodo, String ruta) {
        return false;
    }

    public void verificar(String metodo, String ruta, Function<String, String> parametro, Identidad identidad) {
        String rutaLimpia = ruta.endsWith("/") ? ruta.substring(0, ruta.length() - 1) : ruta;
        switch (metodo.toUpperCase()) {
            case "GET" -> {
                if (rutaLimpia.equals(BASE) || rutaLimpia.equals(BASE + "/aprobacion")) {
                    verificarLectura(identidad, entero(parametro.apply("estudianteId")));
                } else {
                    identidad.exigir(SOLO_DOCENTE_UTP, Rol.DOCENTE, Rol.UTP);
                }
            }
            case "POST" -> identidad.exigir(SOLO_ESTUDIANTE, Rol.ESTUDIANTE);
            default -> identidad.exigir(SOLO_DOCENTE_UTP, Rol.DOCENTE, Rol.UTP);
        }
    }

    /** El estudiante solo registra resultados a su nombre. */
    public void verificarResultadoPropio(Identidad identidad, Integer estudianteFicticioId) {
        if (identidad != null && identidad.rol() == Rol.ESTUDIANTE
                && (estudianteFicticioId == null || estudianteFicticioId != identidad.usuarioId())) {
            throw new AccesoDenegadoException(REGISTRO_AJENO);
        }
    }

    private void verificarLectura(Identidad identidad, Integer estudianteId) {
        switch (identidad.rol()) {
            case DOCENTE, UTP -> { }
            case ESTUDIANTE -> {
                if (estudianteId == null || estudianteId != identidad.usuarioId()) {
                    throw new AccesoDenegadoException(SOLO_PROPIOS);
                }
            }
            case APODERADO -> {
                if (estudianteId == null || !vinculos.estudiantesVinculados(identidad).contains(estudianteId)) {
                    throw new AccesoDenegadoException(NO_VINCULADO);
                }
            }
        }
    }

    private static Integer entero(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return Integer.valueOf(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
