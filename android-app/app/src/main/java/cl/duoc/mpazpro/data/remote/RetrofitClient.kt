package cl.duoc.mpazpro.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Clientes Retrofit de los servicios de la app.
 * 10.0.2.2 es la direccion que el emulador usa para llegar al localhost del PC.
 */
object RetrofitClient {

    private const val URL_RESULTADOS = "http://10.0.2.2:9081/"
    private const val URL_CONTENIDOS = "http://10.0.2.2:9082/"
    private const val URL_USUARIOS = "http://10.0.2.2:9083/"

    private const val URL_DOG_CEO = "https://dog.ceo/"

    /** Cliente HTTP de los microservicios: envía la identidad de la sesión en cada petición. */
    private val clienteConSesion: OkHttpClient by lazy {
        OkHttpClient.Builder().addInterceptor(CabecerasSesionInterceptor()).build()
    }

    private fun crear(baseUrl: String, conSesion: Boolean = true): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .apply { if (conSesion) client(clienteConSesion) }
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    /** ms-resultados (puerto 9081) */
    val resultados: Retrofit by lazy { crear(URL_RESULTADOS) }

    /** ms-contenidos (puerto 9082) */
    val contenidos: Retrofit by lazy { crear(URL_CONTENIDOS) }

    /** ms-usuarios (puerto 9083) */
    val usuarios: Retrofit by lazy { crear(URL_USUARIOS) }

    /** API externa: no recibe datos de la sesión. */
    val dogCeo: Retrofit by lazy { crear(URL_DOG_CEO, conSesion = false) }
}
