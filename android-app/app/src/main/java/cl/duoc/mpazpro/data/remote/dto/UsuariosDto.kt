package cl.duoc.mpazpro.data.remote.dto

/** Usuario que devuelve ms-usuarios (nunca incluye la contraseña). */
data class UsuarioDto(
    val id: Int,
    val nombre: String,
    val apellido: String,
    val correo: String,
    val rol: String,
    val activo: Boolean = true,
    val permisos: List<String> = emptyList()
)

data class LoginRequest(val correo: String, val password: String)

/** Registro público: ms-usuarios solo lo acepta con rol APODERADO. */
data class RegistroRequest(
    val nombre: String,
    val apellido: String,
    val correo: String,
    val password: String,
    val correoEstudiante: String,
    val rol: String = "APODERADO"
)

data class RecuperarRequest(val correo: String)

/** El MVP no tiene servidor de correo: el código viaja en la respuesta y la app lo muestra. */
data class RecuperarDto(val mensaje: String?, val codigo: String, val minutosVigencia: Int)

data class RestablecerRequest(val correo: String, val codigo: String, val passwordNueva: String)

data class PerfilRequest(val nombre: String, val apellido: String, val correo: String)

data class CambioPasswordRequest(val passwordActual: String, val passwordNueva: String)

/** Cuerpo de error de ms-usuarios: status, mensaje y, si falló la validación, el mapa errores por campo. */
data class ErrorDto(
    val status: Int? = null,
    val mensaje: String? = null,
    val errores: Map<String, String>? = null
)

/** Solicitud de vínculo tal como la devuelve ms-usuarios. */
data class VinculoDto(
    val id: Int,
    val apoderadoId: Int,
    val apoderadoNombre: String?,
    val estudianteId: Int,
    val estudianteNombre: String?,
    val estudianteCorreo: String?,
    val estado: String?,
    val fechaSolicitud: Long?
)

data class VinculoRequest(val correoEstudiante: String)
