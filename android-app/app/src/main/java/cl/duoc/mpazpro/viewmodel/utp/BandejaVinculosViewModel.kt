package cl.duoc.mpazpro.viewmodel.utp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.preferences.SesionStore
import cl.duoc.mpazpro.data.repository.VinculosRemoteRepository
import cl.duoc.mpazpro.data.repository.VinculosRepository
import cl.duoc.mpazpro.domain.usuario.Permiso
import cl.duoc.mpazpro.domain.usuario.Vinculo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BandejaVinculosUiState(
    val pendientes: List<Vinculo> = emptyList(),
    val cargando: Boolean = false,
    /** Vínculo que se está aprobando o rechazando. */
    val procesandoId: Int? = null,
    /** Vínculo que espera la confirmación del rechazo. */
    val porRechazar: Vinculo? = null,
    val sinPermiso: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

/**
 * Bandeja de la UTP con las solicitudes de vínculo pendientes. Aprobar activa la cuenta del
 * apoderado; rechazar pide confirmación. Solo funciona con el permiso VALIDAR_VINCULOS.
 */
class BandejaVinculosViewModel(
    private val sesionStore: SesionStore,
    private val repository: VinculosRepository = VinculosRemoteRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(BandejaVinculosUiState())
    val estado: StateFlow<BandejaVinculosUiState> = _estado.asStateFlow()

    private var autorizado = false

    init {
        viewModelScope.launch {
            autorizado = sesionStore.usuario.first()?.tienePermiso(Permiso.VALIDAR_VINCULOS) == true
            if (autorizado) cargar() else _estado.update { it.copy(sinPermiso = true) }
        }
    }

    /** Refresca la lista. Tras un error al resolver se conserva ese mensaje. */
    fun cargar(conservarError: Boolean = false) {
        if (!autorizado || _estado.value.cargando) return
        _estado.update { it.copy(cargando = true, error = if (conservarError) it.error else null) }
        viewModelScope.launch {
            repository.pendientes()
                .onSuccess { lista -> _estado.update { it.copy(cargando = false, pendientes = lista) } }
                .onFailure { error ->
                    _estado.update {
                        it.copy(cargando = false, error = error.message ?: "No se pudieron cargar las solicitudes.")
                    }
                }
        }
    }

    fun aprobar(vinculo: Vinculo) = resolver(vinculo, aprobar = true)

    fun pedirRechazo(vinculo: Vinculo) = _estado.update { it.copy(porRechazar = vinculo, mensaje = null) }

    fun cancelarRechazo() = _estado.update { it.copy(porRechazar = null) }

    fun confirmarRechazo() {
        val vinculo = _estado.value.porRechazar ?: return
        _estado.update { it.copy(porRechazar = null) }
        resolver(vinculo, aprobar = false)
    }

    fun descartarMensaje() = _estado.update { it.copy(mensaje = null) }

    private fun resolver(vinculo: Vinculo, aprobar: Boolean) {
        if (!autorizado || _estado.value.procesandoId != null) return
        _estado.update { it.copy(procesandoId = vinculo.id, error = null, mensaje = null) }
        viewModelScope.launch {
            val resultado = if (aprobar) repository.aprobar(vinculo.id) else repository.rechazar(vinculo.id)
            resultado
                .onSuccess {
                    val accion = if (aprobar) "Aprobaste" else "Rechazaste"
                    _estado.update { actual ->
                        actual.copy(
                            procesandoId = null,
                            pendientes = actual.pendientes.filterNot { it.id == vinculo.id },
                            mensaje = "$accion el vínculo de ${vinculo.apoderadoNombre} con ${vinculo.estudianteNombre}."
                        )
                    }
                    cargar()
                }
                .onFailure { error ->
                    _estado.update {
                        it.copy(procesandoId = null, error = error.message ?: "No se pudo actualizar la solicitud.")
                    }
                    cargar(conservarError = true)
                }
        }
    }
}
