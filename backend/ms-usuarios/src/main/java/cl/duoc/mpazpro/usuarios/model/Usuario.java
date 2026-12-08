package cl.duoc.mpazpro.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.util.EnumSet;
import java.util.Set;

/**
 * Clase abstracta base de todos los usuarios. Cada rol es una subclase que define sus
 * propios permisos (polimorfismo). Se guarda en una sola tabla y la columna "rol"
 * indica qué subclase corresponde a cada fila.
 */
@Entity
@Table(name = "usuarios")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "rol", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 60)
    private String apellido;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(nullable = false)
    private Long fechaCreacion;

    /** Rol que representa la subclase. */
    public abstract Rol getRol();

    /** Permisos propios del rol. Cada subclase los sobrescribe. */
    public abstract Set<Permiso> permisos();

    /** Todos los roles pueden editar su perfil; las subclases suman sus permisos a este. */
    protected Set<Permiso> permisosBase() {
        return EnumSet.of(Permiso.EDITAR_PERFIL);
    }

    public boolean tienePermiso(Permiso permiso) {
        return permisos().contains(permiso);
    }

    /** Crea la subclase que corresponde al rol (fábrica). */
    public static Usuario crear(Rol rol) {
        return switch (rol) {
            case UTP -> new UsuarioUtp();
            case DOCENTE -> new UsuarioDocente();
            case ESTUDIANTE -> new UsuarioEstudiante();
            case APODERADO -> new UsuarioApoderado();
        };
    }

    public String getNombreCompleto() {
        return nombre + " " + apellido;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public Long getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(Long fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
