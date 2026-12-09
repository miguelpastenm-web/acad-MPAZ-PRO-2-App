package cl.duoc.mpazpro.viewmodel.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.preferences.SesionStore
import cl.duoc.mpazpro.data.repository.UsuariosRemoteRepository
import cl.duoc.mpazpro.data.repository.UsuariosRepository
import cl.duoc.mpazpro.domain.usuario.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val usuario: Usuario? = null,
    val nombre: String = "",
    val apellido: String = "",
    val correo: String = "",
    val errorNombre: String? = null,
    val errorApellido: String? = null,
    val errorCorreo: String? = null,
    val passwordActual: String = "",
    val passwordNueva: String = "",
    val confirmacion: String = "",
    val errorPasswordActual: String? = null,
    val errorPasswordNueva: String? = null,
    val errorConfirmacion: String? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null
) {
    /** Hay cambios sin guardar en los datos personales. */
    val perfilModificado: Boolean
        get() = usuario != null &&
            (nombre.trim() != usuario.nombre || apellido.trim() != usuario.apellido ||
                !correo.trim().equals(usuario.correo, ignoreCase = true))
}

/**
 * Perfil de cualquier rol: edita nombre, apellido y correo, y cambia la contraseña.
 * Al guardar actualiza también la sesión del dispositivo.
 */
class PerfilViewModel(
    private val sesionStore: SesionStore,
    private val repository: UsuariosRepository = UsuariosRemoteRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            sesionStore.usuario.first()?.let { cargar(it) }
        }
    }

    private fun cargar(usuario: Usuario) {
        _estado.update {
            it.copy(usuario = usuario, nombre = usuario.nombre, apellido = usuario.apellido, correo = usuario.correo)
        }
    }

    fun onNombreChange(valor: String) = _estado.update { it.copy(nombre = valor, errorNombre = null, mensaje = null, error = null) }
    fun onApellidoChange(valor: String) = _estado.update { it.copy(apellido = valor, errorApellido = null, mensaje = null, error = null) }
    fun onCorreoChange(valor: String) = _estado.update { it.copy(correo = valor, errorCorreo = null, mensaje = null, error = null) }
    fun onPasswordActualChange(valor: String) =
        _estado.update { it.copy(passwordActual = valor, errorPasswordActual = null, mensaje = null, error = null) }
    fun onPasswordNuevaChange(valor: String) =
        _estado.update { it.copy(passwordNueva = valor, errorPasswordNueva = null, mensaje = null, error = null) }
    fun onConfirmacionChange(valor: String) =
        _estado.update { it.copy(confirmacion = valor, errorConfirmacion = null, mensaje = null, error = null) }

    fun guardarPerfil() {
        val actual = _estado.value
        val usuario = actual.usuario ?: return
        if (actual.cargando) return
        val errorNombre = ValidacionesCuenta.nombre(actual.nombre, "nombre")
        val errorApellido = ValidacionesCuenta.nombre(actual.apellido, "apellido")
        val errorCorreo = ValidacionesCuenta.correo(actual.correo)
        if (errorNombre != null || errorApellido != null || errorCorreo != null) {
            _estado.update { it.copy(errorNombre = errorNombre, errorApellido = errorApellido, errorCorreo = errorCorreo) }
            return
        }
        _estado.update { it.copy(cargando = true, mensaje = null, error = null) }
        viewModelScope.launch {
            repository.actualizarPerfil(usuario.id, actual.nombre, actual.apellido, actual.correo)
                .onSuccess { actualizado ->
                    sesionStore.guardar(actualizado)
                    cargar(actualizado)
                    _estado.update { it.copy(cargando = false, mensaje = "Perfil actualizado.") }
                }
                .onFailure { error -> mostrarError(error) }
        }
    }

    fun cambiarPassword() {
        val actual = _estado.value
        val usuario = actual.usuario ?: return
        if (actual.cargando) return
        val errorActual = ValidacionesCuenta.passwordLogin(actual.passwordActual)
        val errorNueva = ValidacionesCuenta.passwordNueva(actual.passwordNueva)
            ?: if (actual.passwordNueva == actual.passwordActual) "La nueva contraseña debe ser distinta a la actual." else null
        val errorConfirmacion = ValidacionesCuenta.confirmacion(actual.passwordNueva, actual.confirmacion)
        if (errorActual != null || errorNueva != null || errorConfirmacion != null) {
            _estado.update {
                it.copy(
                    errorPasswordActual = errorActual,
                    errorPasswordNueva = errorNueva,
                    errorConfirmacion = errorConfirmacion
                )
            }
            return
        }
        _estado.update { it.copy(cargando = true, mensaje = null, error = null) }
        viewModelScope.launch {
            repository.cambiarPassword(usuario.id, actual.passwordActual, actual.passwordNueva)
                .onSuccess {
                    _estado.update {
                        it.copy(
                            cargando = false,
                            passwordActual = "",
                            passwordNueva = "",
                            confirmacion = "",
                            mensaje = "Contraseña actualizada."
                        )
                    }
                }
                .onFailure { error -> mostrarError(error) }
        }
    }

    private fun mostrarError(error: Throwable) {
        _estado.update { it.copy(cargando = false, error = error.message ?: "No se pudo completar la operación.") }
    }
}
