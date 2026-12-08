package cl.duoc.mpazpro.usuarios.dto;

import cl.duoc.mpazpro.usuarios.model.Permiso;
import cl.duoc.mpazpro.usuarios.model.Rol;
import cl.duoc.mpazpro.usuarios.model.Usuario;
import java.util.Set;
import java.util.TreeSet;

/** Usuario sin el hash de la contraseña. Incluye los permisos del rol para la app. */
public record UsuarioResponse(
        Integer id,
        String nombre,
        String apellido,
        String correo,
        Rol rol,
        boolean activo,
        Set<Permiso> permisos
) {
    public static UsuarioResponse desde(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getApellido(),
                usuario.getCorreo(), usuario.getRol(), usuario.isActivo(), new TreeSet<>(usuario.permisos()));
    }
}
