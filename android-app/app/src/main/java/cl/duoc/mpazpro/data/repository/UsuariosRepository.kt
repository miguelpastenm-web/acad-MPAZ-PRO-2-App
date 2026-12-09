package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.RetrofitClient
import cl.duoc.mpazpro.data.remote.UsuariosApi
import cl.duoc.mpazpro.data.remote.dto.CambioPasswordRequest
import cl.duoc.mpazpro.data.remote.dto.ErrorDto
import cl.duoc.mpazpro.data.remote.dto.LoginRequest
import cl.duoc.mpazpro.data.remote.dto.PerfilRequest
import cl.duoc.mpazpro.data.remote.dto.RecuperarRequest
import cl.duoc.mpazpro.data.remote.dto.RegistroRequest
import cl.duoc.mpazpro.data.remote.dto.RestablecerRequest
import cl.duoc.mpazpro.data.remote.dto.UsuarioDto
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.Response

/** Datos del formulario de registro de apoderado. */
data class RegistroApoderado(
    val nombre: String,
    val apellido: String,
    val correo: String,
    val password: String,
    val correoEstudiante: String
)

/** Código de recuperación que en el MVP reemplaza al correo. */
data class CodigoRecuperacion(val codigo: String, val minutosVigencia: Int)

/**
 * Operaciones de cuenta contra ms-usuarios. Los ViewModels dependen de esta interfaz,
 * así las pruebas pueden reemplazar el servidor.
 */
interface UsuariosRepository {
    suspend fun login(correo: String, password: String): Result<Usuario>
    suspend fun registrarApoderado(datos: RegistroApoderado): Result<Usuario>
    suspend fun solicitarCodigo(correo: String): Result<CodigoRecuperacion>
    suspend fun restablecer(correo: String, codigo: String, passwordNueva: String): Result<Unit>
    suspend fun actualizarPerfil(id: Int, nombre: String, apellido: String, correo: String): Result<Usuario>
    suspend fun cambiarPassword(id: Int, passwordActual: String, passwordNueva: String): Result<Unit>
}

/**
 * Implementación con Retrofit; los errores HTTP se traducen en [LlamadasUsuarios].
 */
class UsuariosRemoteRepository(
    private val api: UsuariosApi = RetrofitClient.usuarios.create(UsuariosApi::class.java)
) : UsuariosRepository {

    override suspend fun login(correo: String, password: String): Result<Usuario> =
        ejecutar({ api.login(LoginRequest(correo.trim().lowercase(), password)) }) { it.aDominio() }

    override suspend fun registrarApoderado(datos: RegistroApoderado): Result<Usuario> = ejecutar({
        api.registro(
            RegistroRequest(
                nombre = datos.nombre.trim(),
                apellido = datos.apellido.trim(),
                correo = datos.correo.trim().lowercase(),
                password = datos.password,
                correoEstudiante = datos.correoEstudiante.trim().lowercase()
            )
        )
    }) { it.aDominio() }

    override suspend fun solicitarCodigo(correo: String): Result<CodigoRecuperacion> =
        ejecutar({ api.recuperar(RecuperarRequest(correo.trim().lowercase())) }) {
            CodigoRecuperacion(it.codigo, it.minutosVigencia)
        }

    override suspend fun restablecer(correo: String, codigo: String, passwordNueva: String): Result<Unit> =
        ejecutarSinCuerpo(errorDeDatosEsCodigo = true) {
            api.restablecer(RestablecerRequest(correo.trim().lowercase(), codigo.trim(), passwordNueva))
        }

    override suspend fun actualizarPerfil(id: Int, nombre: String, apellido: String, correo: String): Result<Usuario> =
        ejecutar({ api.actualizarPerfil(id, PerfilRequest(nombre.trim(), apellido.trim(), correo.trim().lowercase())) }) {
            it.aDominio()
        }

    override suspend fun cambiarPassword(id: Int, passwordActual: String, passwordNueva: String): Result<Unit> =
        ejecutarSinCuerpo { api.cambiarPassword(id, CambioPasswordRequest(passwordActual, passwordNueva)) }

    private suspend fun <T, R> ejecutar(llamada: suspend () -> Response<T>, convertir: (T) -> R): Result<R> =
        LlamadasUsuarios.conCuerpo(llamada, convertir)

    private suspend fun ejecutarSinCuerpo(
        errorDeDatosEsCodigo: Boolean = false,
        llamada: suspend () -> Response<Unit>
    ): Result<Unit> = LlamadasUsuarios.sinCuerpo(errorDeDatosEsCodigo, llamada)

}

/** Convierte el usuario del servidor en la subclase de [Usuario] que corresponde a su rol. */
internal fun UsuarioDto.aDominio(): Usuario {
    val rolUsuario = Rol.desde(rol) ?: throw AuthException.Rechazada("El servidor envió un rol desconocido: $rol.")
    return Usuario.crear(rolUsuario, id, nombre, apellido, correo)
}

/**
 * Llamadas a ms-usuarios compartidas por los repositorios de cuentas y de vínculos.
 * Convierten cada respuesta en un Result: éxito con el dato, o fallo con una
 * [AuthException] que trae el mensaje para la pantalla.
 */
internal object LlamadasUsuarios {

    private val gson = Gson()

    suspend fun <T, R> conCuerpo(llamada: suspend () -> Response<T>, convertir: (T) -> R): Result<R> =
        llamar(llamada, errorDeDatosEsCodigo = false) { respuesta ->
            val cuerpo = respuesta.body() ?: throw AuthException.Rechazada("El servidor respondió sin datos.")
            convertir(cuerpo)
        }

    suspend fun sinCuerpo(errorDeDatosEsCodigo: Boolean, llamada: suspend () -> Response<Unit>): Result<Unit> =
        llamar(llamada, errorDeDatosEsCodigo) { }

    private suspend fun <T, R> llamar(
        llamada: suspend () -> Response<T>,
        errorDeDatosEsCodigo: Boolean,
        exito: (Response<T>) -> R
    ): Result<R> {
        val respuesta = try {
            llamada()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(AuthException.SinConexion())
        }
        if (!respuesta.isSuccessful) {
            return Result.failure(errorHttp(respuesta.code(), leerMensaje(respuesta), errorDeDatosEsCodigo))
        }
        return try {
            Result.success(exito(respuesta))
        } catch (e: AuthException) {
            Result.failure(e)
        }
    }

    /** Lee el mensaje del cuerpo de error; si falló la validación, usa el primer error por campo. */
    private fun leerMensaje(respuesta: Response<*>): String? = runCatching {
        val error = gson.fromJson(respuesta.errorBody()?.string(), ErrorDto::class.java)
        error?.errores?.values?.firstOrNull() ?: error?.mensaje
    }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun errorHttp(codigo: Int, mensaje: String?, errorDeDatosEsCodigo: Boolean): AuthException = when {
        codigo == 401 && mensaje?.contains("pendiente", ignoreCase = true) == true ->
            AuthException.CuentaPendiente(mensaje)
        codigo == 401 -> mensaje?.let { AuthException.CredencialesInvalidas(it) } ?: AuthException.CredencialesInvalidas()
        codigo == 409 -> mensaje?.let { AuthException.CorreoYaRegistrado(it) } ?: AuthException.CorreoYaRegistrado()
        codigo == 400 && errorDeDatosEsCodigo ->
            mensaje?.let { AuthException.CodigoInvalido(it) } ?: AuthException.CodigoInvalido()
        else -> AuthException.Rechazada(mensaje ?: "Error del servidor ($codigo).")
    }
}
