package cl.duoc.mpazpro.domain.usuario

import cl.duoc.mpazpro.ui.navigation.AppScreens

/**
 * Usuario autenticado. Es una clase abstracta: cada rol es una subclase que define sus
 * propios permisos y su pantalla de inicio (polimorfismo). La navegación llama a
 * [rutaInicio] sin preguntar por el rol.
 */
abstract class Usuario(
    val id: Int,
    val nombre: String,
    val apellido: String,
    val correo: String
) {
    /** Rol que representa la subclase. */
    abstract val rol: Rol

    /** Permisos propios del rol. Cada subclase los sobrescribe. */
    abstract fun permisos(): Set<Permiso>

    /** Ruta de la pantalla con la que empieza el usuario después de iniciar sesión. */
    abstract fun rutaInicio(): String

    /** Todos los roles pueden editar su perfil; las subclases suman sus permisos a este. */
    protected fun permisosBase(): Set<Permiso> = setOf(Permiso.EDITAR_PERFIL)

    fun tienePermiso(permiso: Permiso): Boolean = permiso in permisos()

    val nombreCompleto: String
        get() = "$nombre $apellido".trim()

    /** Mismo usuario con los datos de perfil actualizados. */
    fun conPerfil(nombre: String, apellido: String, correo: String): Usuario =
        crear(rol, id, nombre, apellido, correo)

    override fun equals(other: Any?): Boolean =
        other is Usuario && other.rol == rol && other.id == id && other.nombre == nombre &&
            other.apellido == apellido && other.correo == correo

    override fun hashCode(): Int = listOf(rol, id, nombre, apellido, correo).hashCode()

    override fun toString(): String = "${rol.name}($id, $correo)"

    companion object {
        /** Crea la subclase que corresponde al rol (fábrica). */
        fun crear(rol: Rol, id: Int, nombre: String, apellido: String, correo: String): Usuario =
            when (rol) {
                Rol.UTP -> UsuarioUtp(id, nombre, apellido, correo)
                Rol.DOCENTE -> UsuarioDocente(id, nombre, apellido, correo)
                Rol.ESTUDIANTE -> UsuarioEstudiante(id, nombre, apellido, correo)
                Rol.APODERADO -> UsuarioApoderado(id, nombre, apellido, correo)
            }
    }
}

/** Unidad Técnico Pedagógica: gestiona contenidos y usuarios, y valida los vínculos de apoderados. */
class UsuarioUtp(id: Int, nombre: String, apellido: String, correo: String) :
    Usuario(id, nombre, apellido, correo) {
    override val rol = Rol.UTP
    override fun permisos() = permisosBase() +
        setOf(Permiso.GESTIONAR_CONTENIDOS, Permiso.GESTIONAR_USUARIOS, Permiso.VALIDAR_VINCULOS)
    override fun rutaInicio() = AppScreens.InicioUtp.route
}

/** Docente: asigna objetivos, configura la evaluación y revisa informes. */
class UsuarioDocente(id: Int, nombre: String, apellido: String, correo: String) :
    Usuario(id, nombre, apellido, correo) {
    override val rol = Rol.DOCENTE
    override fun permisos() = permisosBase() + setOf(Permiso.ASIGNAR_OA, Permiso.VER_INFORMES)
    override fun rutaInicio() = AppScreens.InicioDocente.route
}

/** Estudiante: resuelve evaluaciones y ve solo su propio progreso. */
class UsuarioEstudiante(id: Int, nombre: String, apellido: String, correo: String) :
    Usuario(id, nombre, apellido, correo) {
    override val rol = Rol.ESTUDIANTE
    override fun permisos() = permisosBase() + setOf(Permiso.RESOLVER_EVALUACION, Permiso.VER_PROGRESO_PROPIO)
    override fun rutaInicio() = AppScreens.HomeEstudiante.route
}

/** Apoderado: ve en solo lectura el progreso de los estudiantes que la UTP le vinculó. */
class UsuarioApoderado(id: Int, nombre: String, apellido: String, correo: String) :
    Usuario(id, nombre, apellido, correo) {
    override val rol = Rol.APODERADO
    override fun permisos() = permisosBase() + setOf(Permiso.VER_PROGRESO_VINCULADOS)
    override fun rutaInicio() = AppScreens.InicioApoderado.route
}
