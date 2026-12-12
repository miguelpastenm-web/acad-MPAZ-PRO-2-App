package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.domain.usuario.Usuario
import okhttp3.Interceptor
import okhttp3.Response

/** Quién usa la app: id y rol de la cuenta con sesión abierta. */
data class IdentidadSesion(val usuarioId: Int, val rol: String)

/**
 * Identidad de la sesión abierta, disponible para las llamadas de red. La actualiza
 * SesionManager cada vez que la sesión cambia (login, reapertura de la app o cierre).
 */
object SesionActual {
    @Volatile
    var identidad: IdentidadSesion? = null
        private set

    fun actualizar(usuario: Usuario?) {
        identidad = usuario?.let { IdentidadSesion(it.id, it.rol.name) }
    }
}

/**
 * Agrega a cada petición a los microservicios las cabeceras X-Usuario-Id y X-Rol de la sesión.
 * Cada servicio las usa para aplicar los permisos del rol (el MVP no tiene token JWT).
 * Sin sesión (login, registro, recuperar contraseña) la petición sale sin cabeceras.
 */
class CabecerasSesionInterceptor(
    private val identidad: () -> IdentidadSesion? = { SesionActual.identidad }
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val actual = identidad() ?: return chain.proceed(chain.request())
        val conCabeceras = chain.request().newBuilder()
            .header(CABECERA_ID, actual.usuarioId.toString())
            .header(CABECERA_ROL, actual.rol)
            .build()
        return chain.proceed(conCabeceras)
    }

    companion object {
        const val CABECERA_ID = "X-Usuario-Id"
        const val CABECERA_ROL = "X-Rol"
    }
}
