package cl.duoc.mpazpro.domain.usuario

/**
 * Errores de autenticación y perfil. Cada caso trae el mensaje que se muestra en pantalla,
 * así la interfaz no interpreta códigos HTTP.
 */
sealed class AuthException(mensaje: String) : Exception(mensaje) {

    /** Correo o contraseña incorrectos, o cuenta desactivada (401). */
    class CredencialesInvalidas(mensaje: String = "Correo o contraseña incorrectos.") : AuthException(mensaje)

    /** Apoderado registrado cuyo vínculo aún no aprueba la UTP (401). */
    class CuentaPendiente(mensaje: String = "Tu cuenta está pendiente de validación por la UTP.") :
        AuthException(mensaje)

    /** El correo ya pertenece a otra cuenta (409). */
    class CorreoYaRegistrado(mensaje: String = "Ese correo ya está registrado.") : AuthException(mensaje)

    /** Código de recuperación incorrecto, usado o vencido (400 en restablecer). */
    class CodigoInvalido(mensaje: String = "El código no es válido o ya venció.") : AuthException(mensaje)

    /** No hubo respuesta de ms-usuarios. */
    class SinConexion(
        mensaje: String = "No se pudo conectar con ms-usuarios. Revisa que esté encendido."
    ) : AuthException(mensaje)

    /** El servidor rechazó la operación por otro motivo (datos inválidos, cuenta inexistente, error 5xx). */
    class Rechazada(mensaje: String) : AuthException(mensaje)
}
