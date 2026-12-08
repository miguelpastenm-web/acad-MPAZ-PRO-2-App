package cl.duoc.mpazpro.usuarios.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.util.Set;

/** Estudiante: resuelve evaluaciones y ve solo su propio progreso. */
@Entity
@DiscriminatorValue("ESTUDIANTE")
public class UsuarioEstudiante extends Usuario {

    @Override
    public Rol getRol() {
        return Rol.ESTUDIANTE;
    }

    @Override
    public Set<Permiso> permisos() {
        Set<Permiso> permisos = permisosBase();
        permisos.addAll(Set.of(Permiso.RESOLVER_EVALUACION, Permiso.VER_PROGRESO_PROPIO));
        return permisos;
    }
}
