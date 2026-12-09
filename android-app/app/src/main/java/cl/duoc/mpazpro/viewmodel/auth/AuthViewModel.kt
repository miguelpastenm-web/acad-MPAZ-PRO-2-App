package cl.duoc.mpazpro.viewmodel.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.preferences.SesionStore
import cl.duoc.mpazpro.data.repository.UsuariosRemoteRepository
import cl.duoc.mpazpro.data.repository.UsuariosRepository
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la sesión guardada en el dispositivo. */
sealed interface EstadoSesion {
    /** Todavía se está leyendo DataStore. */
    data object Cargando : EstadoSesion
    data object SinSesion : EstadoSesion
    data class Activa(val usuario: Usuario) : EstadoSesion
}

data class LoginUiState(
    val correo: String = "",
    val password: String = "",
    val errorCorreo: String? = null,
    val errorPassword: String? = null,
    val mostrarPassword: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null,
    /** El error es la cuenta de apoderado pendiente: la pantalla lo muestra como aviso, no como falla. */
    val cuentaPendiente: Boolean = false
)

/**
 * Inicio y cierre de sesión. Expone la sesión guardada para decidir la primera pantalla
 * y el estado del formulario de login.
 */
class AuthViewModel(
    private val sesionStore: SesionStore,
    private val repository: UsuariosRepository = UsuariosRemoteRepository()
) : ViewModel() {

    val sesion: StateFlow<EstadoSesion> = sesionStore.usuario
        .map { usuario -> usuario?.let { EstadoSesion.Activa(it) } ?: EstadoSesion.SinSesion }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoSesion.Cargando)

    private val _login = MutableStateFlow(LoginUiState())
    val login: StateFlow<LoginUiState> = _login.asStateFlow()

    fun onCorreoChange(valor: String) {
        _login.update { it.copy(correo = valor, errorCorreo = null, error = null, cuentaPendiente = false) }
    }

    fun onPasswordChange(valor: String) {
        _login.update { it.copy(password = valor, errorPassword = null, error = null, cuentaPendiente = false) }
    }

    fun alternarMostrarPassword() {
        _login.update { it.copy(mostrarPassword = !it.mostrarPassword) }
    }

    /** Valida los campos, llama a ms-usuarios y guarda la sesión. */
    fun iniciarSesion(alIngresar: (Usuario) -> Unit) {
        val actual = _login.value
        if (actual.cargando) return
        val errorCorreo = ValidacionesCuenta.correo(actual.correo)
        val errorPassword = ValidacionesCuenta.passwordLogin(actual.password)
        if (errorCorreo != null || errorPassword != null) {
            _login.update { it.copy(errorCorreo = errorCorreo, errorPassword = errorPassword) }
            return
        }
        _login.update { it.copy(cargando = true, error = null, cuentaPendiente = false) }
        viewModelScope.launch {
            repository.login(actual.correo, actual.password)
                .onSuccess { usuario ->
                    sesionStore.guardar(usuario)
                    _login.value = LoginUiState()
                    alIngresar(usuario)
                }
                .onFailure { error ->
                    _login.update {
                        it.copy(
                            cargando = false,
                            password = "",
                            error = error.message ?: "No se pudo iniciar sesión.",
                            cuentaPendiente = error is AuthException.CuentaPendiente
                        )
                    }
                }
        }
    }

    /** Borra la sesión del dispositivo; la próxima vez la app pedirá el login. */
    fun cerrarSesion(alCerrar: () -> Unit = {}) {
        viewModelScope.launch {
            sesionStore.cerrar()
            _login.value = LoginUiState()
            alCerrar()
        }
    }
}
