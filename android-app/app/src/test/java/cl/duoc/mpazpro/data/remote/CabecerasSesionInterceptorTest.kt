package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CabecerasSesionInterceptorTest {

    private val original = Request.Builder().url("http://10.0.2.2:9081/api/resultados?estudianteId=1").build()
    private val respuesta = mockk<Response>()

    @After
    fun limpiar() = SesionActual.actualizar(null)

    /** Ejecuta el interceptor y devuelve la petición que siguió adelante. */
    private fun interceptar(interceptor: Interceptor): Request {
        val enviada = slot<Request>()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns original
        every { chain.proceed(capture(enviada)) } returns respuesta
        assertEquals(respuesta, interceptor.intercept(chain))
        return enviada.captured
    }

    @Test
    fun conSesionAgregaElIdYElRol() {
        val enviada = interceptar(CabecerasSesionInterceptor { IdentidadSesion(4, "APODERADO") })

        assertEquals("4", enviada.header("X-Usuario-Id"))
        assertEquals("APODERADO", enviada.header("X-Rol"))
        assertEquals(original.url(), enviada.url())
    }

    @Test
    fun sinSesionLaPeticionSaleSinCabeceras() {
        val enviada = interceptar(CabecerasSesionInterceptor { null })

        assertNull(enviada.header("X-Usuario-Id"))
        assertNull(enviada.header("X-Rol"))
    }

    @Test
    fun usaLaSesionActualQueActualizaSesionManager() {
        SesionActual.actualizar(Usuario.crear(Rol.ESTUDIANTE, 1, "Martina", "Rojas", "estudiante@mpaz.cl"))
        assertEquals(IdentidadSesion(1, "ESTUDIANTE"), SesionActual.identidad)

        val enviada = interceptar(CabecerasSesionInterceptor())
        assertEquals("1", enviada.header("X-Usuario-Id"))
        assertEquals("ESTUDIANTE", enviada.header("X-Rol"))

        SesionActual.actualizar(null)
        assertNull(interceptar(CabecerasSesionInterceptor()).header("X-Rol"))
    }
}
