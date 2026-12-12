package cl.duoc.mpazpro.usuarios.seguridad;

import cl.duoc.mpazpro.usuarios.model.Rol;
import java.util.Arrays;

/**
 * Usuario que hace la solicitud, según las cabeceras que la app toma de la sesión.
 * El MVP no tiene token (JWT): el servicio confía en estas cabeceras y aplica los permisos del rol.
 */
public record Identidad(int usuarioId, Rol rol) {

    public static final String CABECERA_ID = "X-Usuario-Id";
    public static final String CABECERA_ROL = "X-Rol";
    public static final String MENSAJE_SIN_IDENTIDAD = "Falta identificar al usuario";

    /** Lee las cabeceras; si faltan o no son válidas responde 401. */
    public static Identidad desde(String id, String rol) {
        if (id == null || id.isBlank() || rol == null || rol.isBlank()) {
            throw new NoIdentificadoException(MENSAJE_SIN_IDENTIDAD);
        }
        int usuarioId;
        try {
            usuarioId = Integer.parseInt(id.trim());
        } catch (NumberFormatException e) {
            throw new NoIdentificadoException(MENSAJE_SIN_IDENTIDAD);
        }
        if (usuarioId <= 0) {
            throw new NoIdentificadoException(MENSAJE_SIN_IDENTIDAD);
        }
        Rol rolUsuario = Arrays.stream(Rol.values())
                .filter(r -> r.name().equalsIgnoreCase(rol.trim()))
                .findFirst()
                .orElseThrow(() -> new NoIdentificadoException("El rol " + rol.trim() + " no existe"));
        return new Identidad(usuarioId, rolUsuario);
    }

    public boolean esAlguno(Rol... roles) {
        return Arrays.asList(roles).contains(rol);
    }

    /** Corta con 403 si el rol no está entre los permitidos. */
    public void exigir(String mensaje, Rol... roles) {
        if (!esAlguno(roles)) {
            throw new AccesoDenegadoException(mensaje);
        }
    }
}
