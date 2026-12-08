package cl.duoc.mpazpro.viewmodel.auth

/**
 * Validaciones de los formularios de cuenta. Usan las mismas reglas que ms-usuarios para
 * avisar en el campo antes de llamar al servidor. Cada función devuelve el mensaje de error
 * o null si el valor es válido.
 */
object ValidacionesCuenta {

    private val FORMATO_CORREO = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** Al menos 8 caracteres, con una letra y un número (igual que ms-usuarios). */
    private val FORMATO_PASSWORD = Regex("^(?=.*[A-Za-z])(?=.*\\d).{8,}$")
    private val FORMATO_CODIGO = Regex("^\\d{6}$")
    private const val MAXIMO_NOMBRE = 60

    fun correo(valor: String): String? = when {
        valor.isBlank() -> "Ingresa tu correo."
        !FORMATO_CORREO.matches(valor.trim()) -> "El correo no tiene un formato válido."
        else -> null
    }

    fun correoEstudiante(valor: String): String? = when {
        valor.isBlank() -> "Ingresa el correo del estudiante."
        !FORMATO_CORREO.matches(valor.trim()) -> "El correo del estudiante no tiene un formato válido."
        else -> null
    }

    /** En el login solo se exige que no esté vacía: la regla de formato la valida el servidor. */
    fun passwordLogin(valor: String): String? = if (valor.isEmpty()) "Ingresa tu contraseña." else null

    fun passwordNueva(valor: String): String? = when {
        valor.isEmpty() -> "Ingresa una contraseña."
        !FORMATO_PASSWORD.matches(valor) -> "Debe tener al menos 8 caracteres, con una letra y un número."
        else -> null
    }

    fun confirmacion(password: String, confirmacion: String): String? = when {
        confirmacion.isEmpty() -> "Repite la contraseña."
        password != confirmacion -> "Las contraseñas no coinciden."
        else -> null
    }

    fun nombre(valor: String, campo: String): String? = when {
        valor.isBlank() -> "Ingresa tu $campo."
        valor.trim().length > MAXIMO_NOMBRE -> "El $campo admite hasta $MAXIMO_NOMBRE caracteres."
        else -> null
    }

    fun codigo(valor: String): String? = when {
        valor.isBlank() -> "Ingresa el código."
        !FORMATO_CODIGO.matches(valor.trim()) -> "El código tiene 6 dígitos."
        else -> null
    }
}
