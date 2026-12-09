package cl.duoc.mpazpro.viewmodel.apoderado

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.preferences.SesionStore
import cl.duoc.mpazpro.data.repository.VinculosRemoteRepository
import cl.duoc.mpazpro.data.repository.VinculosRepository
import cl.duoc.mpazpro.domain.usuario.EstadoVinculo
import cl.duoc.mpazpro.domain.usuario.Permiso
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.domain.usuario.Vinculo
import cl.duoc.mpazpro.viewmodel.auth.ValidacionesCuenta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApoderadoInicioUiState(
    val apoderado: Usuario? = null,
    /** Estudiantes con vínculo aprobado. */
    val estudiantes: List<Usuario> = emptyList(),
    /** Solicitudes que todavía no están aprobadas (pendientes o rechazadas). */
    val solicitudes: List<Vinculo> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null,
    val sinPermiso: Boolean = false,
    val mostrarSolicitud: Boolean = false,
    val correoSolicitud: String = "",
    val errorCorreoSolicitud: String? = null,
    val enviando: Boolean = false,
    val mensaje: String? = null
)

/**
 * Inicio del apoderado: sus estudiantes vinculados, el estado de sus solicitudes y el
 * formulario para pedir un vínculo nuevo. Solo funciona con el permiso VER_PROGRESO_VINCULADOS.
 */
class ApoderadoInicioViewModel(
    private val sesionStore: SesionStore,
    private val repository: VinculosRepository = VinculosRemoteRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(ApoderadoInicioUiState())
    val estado: StateFlow<ApoderadoInicioUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val usuario = sesionStore.usuario.first()
            if (usuario == null || !usuario.tienePermiso(Permiso.VER_PROGRESO_VINCULADOS)) {
                _estado.update { it.copy(sinPermiso = true) }
            } else {
                _estado.update { it.copy(apoderado = usuario) }
                cargar()
            }
        }
    }

    /** Vuelve a pedir estudiantes y solicitudes a ms-usuarios. */
    fun cargar() {
        val apoderado = _estado.value.apoderado ?: return
        if (_estado.value.cargando) return
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val estudiantes = repository.estudiantesVinculados(apoderado.id)
            val solicitudes = repository.solicitudesDeApoderado(apoderado.id)
            val error = (estudiantes.exceptionOrNull() ?: solicitudes.exceptionOrNull())?.let {
                it.message ?: "No se pudieron cargar tus estudiantes."
            }
            _estado.update { actual ->
                actual.copy(
                    cargando = false,
                    error = error,
                    estudiantes = estudiantes.getOrNull()?.sortedBy { it.nombreCompleto } ?: actual.estudiantes,
                    solicitudes = solicitudes.getOrNull()
                        ?.filter { it.estado != EstadoVinculo.APROBADO }
                        ?.sortedByDescending { it.fechaSolicitud ?: 0L }
                        ?: actual.solicitudes
                )
            }
        }
    }

    fun abrirSolicitud() = _estado.update {
        it.copy(mostrarSolicitud = true, correoSolicitud = "", errorCorreoSolicitud = null, mensaje = null)
    }

    fun cerrarSolicitud() = _estado.update { it.copy(mostrarSolicitud = false, errorCorreoSolicitud = null) }

    fun onCorreoSolicitudChange(valor: String) =
        _estado.update { it.copy(correoSolicitud = valor, errorCorreoSolicitud = null) }

    fun descartarMensaje() = _estado.update { it.copy(mensaje = null) }

    /** Pide un vínculo con otro estudiante; queda pendiente hasta que la UTP lo apruebe. */
    fun solicitarVinculo() {
        val actual = _estado.value
        val apoderado = actual.apoderado ?: return
        if (actual.enviando) return
        val errorCorreo = ValidacionesCuenta.correoEstudiante(actual.correoSolicitud)
            ?: if (actual.correoSolicitud.trim().equals(apoderado.correo, ignoreCase = true)) {
                "El correo del estudiante debe ser distinto al tuyo."
            } else null
        if (errorCorreo != null) {
            _estado.update { it.copy(errorCorreoSolicitud = errorCorreo) }
            return
        }
        _estado.update { it.copy(enviando = true) }
        viewModelScope.launch {
            repository.solicitarVinculo(apoderado.id, actual.correoSolicitud)
                .onSuccess {
                    _estado.update {
                        it.copy(
                            enviando = false,
                            mostrarSolicitud = false,
                            mensaje = "Solicitud enviada. La UTP debe aprobarla para que veas el progreso."
                        )
                    }
                    cargar()
                }
                .onFailure { error ->
                    _estado.update {
                        it.copy(enviando = false, errorCorreoSolicitud = error.message ?: "No se pudo enviar la solicitud.")
                    }
                }
        }
    }
}
