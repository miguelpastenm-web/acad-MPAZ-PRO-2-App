package cl.duoc.mpazpro.domain.usuario

/** Roles de ms-usuarios con el nombre que se muestra en la app. */
enum class Rol(val etiqueta: String) {
    UTP("Jefatura UTP"),
    DOCENTE("Docente"),
    ESTUDIANTE("Estudiante"),
    APODERADO("Apoderado");

    companion object {
        /** Convierte el texto que envía el servidor; devuelve null si el rol no existe. */
        fun desde(texto: String?): Rol? = entries.firstOrNull { it.name.equals(texto?.trim(), ignoreCase = true) }
    }
}
