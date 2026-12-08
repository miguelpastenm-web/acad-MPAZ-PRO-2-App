package cl.duoc.mpazpro.viewmodel.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.repository.RegistroApoderado
import cl.duoc.mpazpro.data.repository.UsuariosRemoteRepository
import cl.duoc.mpazpro.data.repository.UsuariosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Campos del formulario de registro, para asociar cada error a su campo. */
enum class CampoRegistro { NOMBRE, APELLIDO, CORREO, PASSWORD, CONFIRMACION, CORREO_ESTUDIANTE }

data class RegistroUiState(
    val nombre: String = "",
    val apellido: String = "",
    val correo: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val correoEstudiante: String = "",
    val errores: Map<CampoRegistro, String> = emptyMap(),
    val mostrarPassword: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null,
    /** La cuenta se creó y espera la aprobación de la UTP. */
    val registrado: Boolean = false
)

/**
 * Registro público del apoderado. La cuenta queda inactiva hasta que la UTP aprueba el
 * vínculo con el estudiante, por eso al terminar no se abre sesión.
 */
class RegistroViewModel(
    private val repository: UsuariosRepository = UsuariosRemoteRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    fun onCambio(campo: CampoRegistro, valor: String) {
        _estado.update {
            val conValor = when (campo) {
                CampoRegistro.NOMBRE -> it.copy(nombre = valor)
                CampoRegistro.APELLIDO -> it.copy(apellido = valor)
                CampoRegistro.CORREO -> it.copy(correo = valor)
                CampoRegistro.PASSWORD -> it.copy(password = valor)
                CampoRegistro.CONFIRMACION -> it.copy(confirmacion = valor)
                CampoRegistro.CORREO_ESTUDIANTE -> it.copy(correoEstudiante = valor)
            }
            conValor.copy(errores = it.errores - campo, error = null)
        }
    }

    fun alternarMostrarPassword() {
        _estado.update { it.copy(mostrarPassword = !it.mostrarPassword) }
    }

    fun registrar() {
        val actual = _estado.value
        if (actual.cargando || actual.registrado) return
        val errores = validar(actual)
        if (errores.isNotEmpty()) {
            _estado.update { it.copy(errores = errores) }
            return
        }
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val datos = RegistroApoderado(
                actual.nombre, actual.apellido, actual.correo, actual.password, actual.correoEstudiante
            )
            repository.registrarApoderado(datos)
                .onSuccess { _estado.update { it.copy(cargando = false, registrado = true) } }
                .onFailure { error ->
                    _estado.update { it.copy(cargando = false, error = error.message ?: "No se pudo crear la cuenta.") }
                }
        }
    }

    private fun validar(estado: RegistroUiState): Map<CampoRegistro, String> = buildMap {
        ValidacionesCuenta.nombre(estado.nombre, "nombre")?.let { put(CampoRegistro.NOMBRE, it) }
        ValidacionesCuenta.nombre(estado.apellido, "apellido")?.let { put(CampoRegistro.APELLIDO, it) }
        ValidacionesCuenta.correo(estado.correo)?.let { put(CampoRegistro.CORREO, it) }
        ValidacionesCuenta.passwordNueva(estado.password)?.let { put(CampoRegistro.PASSWORD, it) }
        ValidacionesCuenta.confirmacion(estado.password, estado.confirmacion)?.let { put(CampoRegistro.CONFIRMACION, it) }
        val errorEstudiante = ValidacionesCuenta.correoEstudiante(estado.correoEstudiante)
            ?: if (estado.correoEstudiante.trim().equals(estado.correo.trim(), ignoreCase = true)) {
                "El correo del estudiante debe ser distinto al tuyo."
            } else null
        errorEstudiante?.let { put(CampoRegistro.CORREO_ESTUDIANTE, it) }
    }
}
