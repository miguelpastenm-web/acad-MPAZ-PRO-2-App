package cl.duoc.mpazpro.domain.usuario

/** Estado de la solicitud de vínculo entre un apoderado y un estudiante. */
enum class EstadoVinculo(val etiqueta: String) {
    PENDIENTE("Pendiente de la UTP"),
    APROBADO("Aprobado"),
    RECHAZADO("Rechazado");

    companion object {
        /** Convierte el texto del servidor; un valor desconocido se trata como pendiente. */
        fun desde(texto: String?): EstadoVinculo =
            entries.firstOrNull { it.name.equals(texto?.trim(), ignoreCase = true) } ?: PENDIENTE
    }
}

/** Solicitud de vínculo apoderado-estudiante que valida la UTP. */
data class Vinculo(
    val id: Int,
    val apoderadoId: Int,
    val apoderadoNombre: String,
    val estudianteId: Int,
    val estudianteNombre: String,
    val estudianteCorreo: String,
    val estado: EstadoVinculo,
    /** Fecha de la solicitud en milisegundos, o null si el servidor no la envía. */
    val fechaSolicitud: Long?
)
