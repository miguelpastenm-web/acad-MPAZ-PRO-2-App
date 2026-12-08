package cl.duoc.mpazpro.usuarios.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.util.Set;

/** Docente: asigna objetivos, configura la evaluación y revisa informes. */
@Entity
@DiscriminatorValue("DOCENTE")
public class UsuarioDocente extends Usuario {

    @Override
    public Rol getRol() {
        return Rol.DOCENTE;
    }

    @Override
    public Set<Permiso> permisos() {
        Set<Permiso> permisos = permisosBase();
        permisos.addAll(Set.of(Permiso.ASIGNAR_OA, Permiso.VER_INFORMES));
        return permisos;
    }
}
