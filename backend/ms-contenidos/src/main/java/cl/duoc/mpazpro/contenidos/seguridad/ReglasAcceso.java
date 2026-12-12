package cl.duoc.mpazpro.contenidos.seguridad;

import java.util.function.Function;
import org.springframework.stereotype.Component;

/**
 * Quién puede llamar a qué en ms-contenidos. Todos los roles leen el catálogo
 * (objetivos y actividades); solo la UTP lo crea, edita, autoriza o elimina.
 */
@Component
public class ReglasAcceso {

    static final String SOLO_UTP = "Solo la UTP puede modificar el catálogo de objetivos y actividades";

    /** ms-contenidos no tiene rutas públicas: toda la API pide identificar al usuario. */
    public boolean esPublica(String metodo, String ruta) {
        return false;
    }

    public void verificar(String metodo, String ruta, Function<String, String> parametro, Identidad identidad) {
        if ("GET".equalsIgnoreCase(metodo)) {
            return;
        }
        identidad.exigir(SOLO_UTP, Rol.UTP);
    }
}
