package cl.duoc.mpazpro.viewmodel.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.repository.UsuariosRemoteRepository
import cl.duoc.mpazpro.data.repository.UsuariosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pasos de la recuperación: pedir el código, usarlo y terminar. */
enum class PasoRecuperacion { CORREO, CODIGO, LISTO }

data class RecuperarUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.CORREO,
    val correo: String = "",
    val errorCorreo: String? = null,
    /** Código que devolvió ms-usuarios; se muestra como simulación del correo. */
    val codigoSimulado: String? = null,
    val minutosVigencia: Int = 0,
    val codigo: String = "",
    val errorCodigo: String? = null,
    val passwordNueva: String = "",
    val errorPassword: String? = null,
    val confirmacion: String = "",
    val errorConfirmacion: String? = null,
    val cargando: Boolean = false,
    val error: String? = null
)

/** Recuperación de contraseña en dos pasos con el código de 6 dígitos de ms-usuarios. */
class RecuperarViewModel(
    private val repository: UsuariosRepository = UsuariosRemoteRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun onCorreoChange(valor: String) = _estado.update { it.copy(correo = valor, errorCorreo = null, error = null) }
    fun onCodigoChange(valor: String) = _estado.update { it.copy(codigo = valor, errorCodigo = null, error = null) }
    fun onPasswordChange(valor: String) =
        _estado.update { it.copy(passwordNueva = valor, errorPassword = null, error = null) }
    fun onConfirmacionChange(valor: String) =
        _estado.update { it.copy(confirmacion = valor, errorConfirmacion = null, error = null) }

    /** Paso 1: pide el código para el correo. */
    fun solicitarCodigo() {
        val actual = _estado.value
        if (actual.cargando) return
        val errorCorreo = ValidacionesCuenta.correo(actual.correo)
        if (errorCorreo != null) {
            _estado.update { it.copy(errorCorreo = errorCorreo) }
            return
        }
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            repository.solicitarCodigo(actual.correo)
                .onSuccess { codigo ->
                    _estado.update {
                        it.copy(
                            cargando = false,
                            paso = PasoRecuperacion.CODIGO,
                            codigoSimulado = codigo.codigo,
                            minutosVigencia = codigo.minutosVigencia
                        )
                    }
                }
                .onFailure { error -> mostrarError(error) }
        }
    }

    /** Paso 2: cambia la contraseña con el código. */
    fun restablecer() {
        val actual = _estado.value
        if (actual.cargando) return
        val errorCodigo = ValidacionesCuenta.codigo(actual.codigo)
        val errorPassword = ValidacionesCuenta.passwordNueva(actual.passwordNueva)
        val errorConfirmacion = ValidacionesCuenta.confirmacion(actual.passwordNueva, actual.confirmacion)
        if (errorCodigo != null || errorPassword != null || errorConfirmacion != null) {
            _estado.update {
                it.copy(errorCodigo = errorCodigo, errorPassword = errorPassword, errorConfirmacion = errorConfirmacion)
            }
            return
        }
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            repository.restablecer(actual.correo, actual.codigo, actual.passwordNueva)
                .onSuccess { _estado.update { it.copy(cargando = false, paso = PasoRecuperacion.LISTO) } }
                .onFailure { error -> mostrarError(error) }
        }
    }

    /** Vuelve al paso del correo para pedir un código nuevo. */
    fun volverAlCorreo() {
        _estado.update { RecuperarUiState(correo = it.correo) }
    }

    private fun mostrarError(error: Throwable) {
        _estado.update { it.copy(cargando = false, error = error.message ?: "No se pudo completar la operación.") }
    }
}
