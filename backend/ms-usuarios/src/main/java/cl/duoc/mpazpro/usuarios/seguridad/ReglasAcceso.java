package cl.duoc.mpazpro.usuarios.seguridad;

import cl.duoc.mpazpro.usuarios.model.Rol;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Quién puede llamar a qué en ms-usuarios:
 * <ul>
 *   <li>/api/auth/** (registro, login y recuperación) es público.</li>
 *   <li>Listar, crear, desactivar y reactivar cuentas, y la bandeja de vínculos: solo la UTP.</li>
 *   <li>Editar el perfil y cambiar la contraseña: solo el propio usuario.</li>
 *   <li>Ver el propio usuario, y los vínculos y estudiantes de un apoderado: el propio usuario o la UTP.</li>
 * </ul>
 * Cualquier otra ruta queda solo para la UTP.
 */
@Component
public class ReglasAcceso {

    static final String SOLO_UTP = "Solo la UTP puede realizar esta acción";
    static final String SOLO_PROPIO = "Solo puedes modificar tu propia cuenta";
    static final String PROPIO_O_UTP = "Solo puedes ver los datos de tu propia cuenta";

    private static final Pattern USUARIO = Pattern.compile("^/api/usuarios/(\\d+)(/[^/]+)?(/\\d+)?$");

    public boolean esPublica(String metodo, String ruta) {
        return ruta.equals("/api/auth") || ruta.startsWith("/api/auth/");
    }

    public void verificar(String metodo, String ruta, Function<String, String> parametro, Identidad identidad) {
        String rutaLimpia = ruta.endsWith("/") ? ruta.substring(0, ruta.length() - 1) : ruta;
        Matcher m = USUARIO.matcher(rutaLimpia);
        if (!m.matches()) {
            // /api/usuarios (listar y crear), /api/vinculos/** (bandeja) y cualquier otra ruta.
            identidad.exigir(SOLO_UTP, Rol.UTP);
            return;
        }
        int id = Integer.parseInt(m.group(1));
        String sub = m.group(2) == null ? "" : m.group(2);
        boolean conSegundoId = m.group(3) != null;
        boolean propio = identidad.usuarioId() == id;
        String verbo = metodo.toUpperCase();

        if (conSegundoId) {
            // POST /api/usuarios/{apoderadoId}/estudiantes/{estudianteId}: la UTP crea un vínculo aprobado.
            identidad.exigir(SOLO_UTP, Rol.UTP);
            return;
        }
        switch (sub) {
            case "" -> {
                if (verbo.equals("PUT")) {
                    exigirPropio(propio, SOLO_PROPIO);
                } else if (verbo.equals("GET")) {
                    exigirPropioOUtp(propio, identidad);
                } else {
                    identidad.exigir(SOLO_UTP, Rol.UTP);
                }
            }
            case "/password" -> exigirPropio(propio, SOLO_PROPIO);
            case "/vinculos", "/estudiantes" -> exigirPropioOUtp(propio, identidad);
            default -> identidad.exigir(SOLO_UTP, Rol.UTP);
        }
    }

    private static void exigirPropio(boolean propio, String mensaje) {
        if (!propio) {
            throw new AccesoDenegadoException(mensaje);
        }
    }

    private static void exigirPropioOUtp(boolean propio, Identidad identidad) {
        if (!propio && identidad.rol() != Rol.UTP) {
            throw new AccesoDenegadoException(PROPIO_O_UTP);
        }
    }
}
