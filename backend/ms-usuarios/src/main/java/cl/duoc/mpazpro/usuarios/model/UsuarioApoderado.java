package cl.duoc.mpazpro.usuarios.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.util.Set;

/** Apoderado: ve en solo lectura el progreso de los estudiantes que la UTP le vinculó. */
@Entity
@DiscriminatorValue("APODERADO")
public class UsuarioApoderado extends Usuario {

    @Override
    public Rol getRol() {
        return Rol.APODERADO;
    }

    @Override
    public Set<Permiso> permisos() {
        Set<Permiso> permisos = permisosBase();
        permisos.addAll(Set.of(Permiso.VER_PROGRESO_VINCULADOS));
        return permisos;
    }
}
