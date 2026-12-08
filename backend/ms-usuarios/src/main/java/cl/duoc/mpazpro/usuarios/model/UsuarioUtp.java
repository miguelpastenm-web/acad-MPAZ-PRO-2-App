package cl.duoc.mpazpro.usuarios.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.util.Set;

/** Unidad Técnico Pedagógica: gestiona contenidos y usuarios, y valida los vínculos de apoderados. */
@Entity
@DiscriminatorValue("UTP")
public class UsuarioUtp extends Usuario {

    @Override
    public Rol getRol() {
        return Rol.UTP;
    }

    @Override
    public Set<Permiso> permisos() {
        Set<Permiso> permisos = permisosBase();
        permisos.addAll(Set.of(Permiso.GESTIONAR_CONTENIDOS, Permiso.GESTIONAR_USUARIOS, Permiso.VALIDAR_VINCULOS));
        return permisos;
    }
}
