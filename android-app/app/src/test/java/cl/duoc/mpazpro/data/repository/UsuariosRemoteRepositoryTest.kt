package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.UsuariosApi
import cl.duoc.mpazpro.data.remote.dto.CambioPasswordRequest
import cl.duoc.mpazpro.data.remote.dto.LoginRequest
import cl.duoc.mpazpro.data.remote.dto.PerfilRequest
import cl.duoc.mpazpro.data.remote.dto.RecuperarDto
import cl.duoc.mpazpro.data.remote.dto.RecuperarRequest
import cl.duoc.mpazpro.data.remote.dto.RegistroRequest
import cl.duoc.mpazpro.data.remote.dto.RestablecerRequest
import cl.duoc.mpazpro.data.remote.dto.UsuarioDto
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.UsuarioApoderado
import cl.duoc.mpazpro.domain.usuario.UsuarioDocente
import cl.duoc.mpazpro.domain.usuario.UsuarioUtp
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class UsuariosRemoteRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val repository = UsuariosRemoteRepository(api)
    private val utp = UsuarioDto(3, "Clara", "Soto", "utp@mpaz.cl", "UTP", true, listOf("GESTIONAR_USUARIOS"))

    private fun <T> error(codigo: Int, json: String): Response<T> =
        Response.error(codigo, ResponseBody.create(MediaType.get("application/json"), json))

    private inline fun <reified E : AuthException> Result<*>.falloCon(mensaje: String) {
        val excepcion = exceptionOrNull()
        assertTrue("Se esperaba ${E::class.simpleName} y llegó $excepcion", excepcion is E)
        assertEquals(mensaje, excepcion!!.message)
    }

    @Test
    fun loginNormalizaElCorreoYDevuelveLaSubclaseDelRol() = runTest {
        coEvery { api.login(LoginRequest("utp@mpaz.cl", "Mpaz2026")) } returns Response.success(utp)

        val usuario = repository.login("  UTP@mpaz.cl ", "Mpaz2026").getOrThrow()

        assertTrue(usuario is UsuarioUtp)
        assertEquals(3, usuario.id)
        assertEquals("Clara Soto", usuario.nombreCompleto)
    }

    @Test
    fun loginConCuentaPendienteDevuelveCuentaPendiente() = runTest {
        coEvery { api.login(any()) } returns
            error(401, """{"status":401,"mensaje":"Tu cuenta está pendiente de validación por la UTP"}""")

        repository.login("luis@mpaz.cl", "clave1234")
            .falloCon<AuthException.CuentaPendiente>("Tu cuenta está pendiente de validación por la UTP")
    }

    @Test
    fun loginConClaveIncorrectaUsaElMensajeDelServidor() = runTest {
        coEvery { api.login(any()) } returns error(401, """{"status":401,"mensaje":"Correo o contraseña incorrectos"}""")

        repository.login("utp@mpaz.cl", "mala").falloCon<AuthException.CredencialesInvalidas>("Correo o contraseña incorrectos")
    }

    @Test
    fun unErrorSinCuerpoLegibleUsaElMensajePorDefecto() = runTest {
        coEvery { api.login(any()) } returns error(401, "no es json")

        repository.login("utp@mpaz.cl", "mala").falloCon<AuthException.CredencialesInvalidas>("Correo o contraseña incorrectos.")
    }

    @Test
    fun sinServidorDevuelveSinConexion() = runTest {
        coEvery { api.login(any()) } throws IOException("Connection refused")

        assertTrue(repository.login("utp@mpaz.cl", "Mpaz2026").exceptionOrNull() is AuthException.SinConexion)
    }

    @Test(expected = CancellationException::class)
    fun laCancelacionNoSeConvierteEnError() = runTest {
        coEvery { api.login(any()) } throws CancellationException("cancelado")

        repository.login("utp@mpaz.cl", "Mpaz2026")
    }

    @Test
    fun unaRespuestaExitosaSinCuerpoEsUnError() = runTest {
        coEvery { api.login(any()) } returns Response.success(null)

        repository.login("utp@mpaz.cl", "Mpaz2026").falloCon<AuthException.Rechazada>("El servidor respondió sin datos.")
    }

    @Test
    fun unRolDesconocidoEsUnError() = runTest {
        coEvery { api.login(any()) } returns Response.success(utp.copy(rol = "DIRECTOR"))

        repository.login("utp@mpaz.cl", "Mpaz2026")
            .falloCon<AuthException.Rechazada>("El servidor envió un rol desconocido: DIRECTOR.")
    }

    @Test
    fun registraUnApoderadoConRolApoderadoYDatosLimpios() = runTest {
        val esperado = RegistroRequest("Luis", "Paz", "luis@mpaz.cl", "clave1234", "estudiante@mpaz.cl", "APODERADO")
        coEvery { api.registro(esperado) } returns
            Response.success(UsuarioDto(9, "Luis", "Paz", "luis@mpaz.cl", "APODERADO", false))

        val usuario = repository.registrarApoderado(
            RegistroApoderado(" Luis ", " Paz", "Luis@MPAZ.cl", "clave1234", " Estudiante@mpaz.cl ")
        ).getOrThrow()

        assertTrue(usuario is UsuarioApoderado)
        coVerify(exactly = 1) { api.registro(esperado) }
    }

    @Test
    fun registroConCorreoRepetidoDevuelveCorreoYaRegistrado() = runTest {
        coEvery { api.registro(any()) } returns error(409, """{"status":409,"mensaje":"El correo luis@mpaz.cl ya está registrado"}""")

        repository.registrarApoderado(RegistroApoderado("Luis", "Paz", "luis@mpaz.cl", "clave1234", "e@mpaz.cl"))
            .falloCon<AuthException.CorreoYaRegistrado>("El correo luis@mpaz.cl ya está registrado")
    }

    @Test
    fun registroConEstudianteInexistenteMuestraElMensajeDelServidor() = runTest {
        coEvery { api.registro(any()) } returns error(404, """{"status":404,"mensaje":"No existe un estudiante con ese correo"}""")

        repository.registrarApoderado(RegistroApoderado("Luis", "Paz", "luis@mpaz.cl", "clave1234", "x@mpaz.cl"))
            .falloCon<AuthException.Rechazada>("No existe un estudiante con ese correo")
    }

    @Test
    fun losErroresDeValidacionMuestranElPrimerErrorPorCampo() = runTest {
        coEvery { api.registro(any()) } returns error(
            400,
            """{"status":400,"mensaje":"Datos inválidos","errores":{"password":"La contraseña debe tener al menos 8 caracteres, con una letra y un número"}}"""
        )

        repository.registrarApoderado(RegistroApoderado("Luis", "Paz", "luis@mpaz.cl", "corta", "e@mpaz.cl"))
            .falloCon<AuthException.Rechazada>("La contraseña debe tener al menos 8 caracteres, con una letra y un número")
    }

    @Test
    fun unErrorDelServidorSinMensajeIndicaElCodigo() = runTest {
        coEvery { api.registro(any()) } returns error(500, "")

        repository.registrarApoderado(RegistroApoderado("Luis", "Paz", "luis@mpaz.cl", "clave1234", "e@mpaz.cl"))
            .falloCon<AuthException.Rechazada>("Error del servidor (500).")
    }

    @Test
    fun solicitaElCodigoDeRecuperacion() = runTest {
        coEvery { api.recuperar(RecuperarRequest("ana@mpaz.cl")) } returns
            Response.success(RecuperarDto("Código generado", "042913", 10))

        assertEquals(CodigoRecuperacion("042913", 10), repository.solicitarCodigo("Ana@mpaz.cl ").getOrThrow())
    }

    @Test
    fun recuperarConCorreoInexistenteMuestraElMensaje() = runTest {
        coEvery { api.recuperar(any()) } returns error(404, """{"status":404,"mensaje":"No existe una cuenta con ese correo"}""")

        repository.solicitarCodigo("nadie@mpaz.cl").falloCon<AuthException.Rechazada>("No existe una cuenta con ese correo")
    }

    @Test
    fun restableceLaContrasenaConElCodigo() = runTest {
        coEvery { api.restablecer(RestablecerRequest("ana@mpaz.cl", "042913", "nueva1234")) } returns
            Response.success(204, Unit)

        assertTrue(repository.restablecer("ana@mpaz.cl", " 042913 ", "nueva1234").isSuccess)
    }

    @Test
    fun restablecerConCodigoVencidoDevuelveCodigoInvalido() = runTest {
        coEvery { api.restablecer(any()) } returns error(400, """{"status":400,"mensaje":"El código no es válido o ya venció"}""")

        repository.restablecer("ana@mpaz.cl", "000000", "nueva1234")
            .falloCon<AuthException.CodigoInvalido>("El código no es válido o ya venció")
    }

    @Test
    fun restablecerSinMensajeUsaElTextoPorDefecto() = runTest {
        coEvery { api.restablecer(any()) } returns error(400, "")

        repository.restablecer("ana@mpaz.cl", "000000", "nueva1234")
            .falloCon<AuthException.CodigoInvalido>("El código no es válido o ya venció.")
    }

    @Test
    fun actualizaElPerfil() = runTest {
        coEvery { api.actualizarPerfil(5, PerfilRequest("Ana", "Rojas", "ana@mpaz.cl")) } returns
            Response.success(UsuarioDto(5, "Ana", "Rojas", "ana@mpaz.cl", "DOCENTE"))

        val usuario = repository.actualizarPerfil(5, " Ana ", "Rojas ", "ANA@mpaz.cl").getOrThrow()

        assertTrue(usuario is UsuarioDocente)
        assertEquals("ana@mpaz.cl", usuario.correo)
    }

    @Test
    fun actualizarConCorreoAjenoSinMensajeUsaElTextoPorDefecto() = runTest {
        coEvery { api.actualizarPerfil(any(), any()) } returns error(409, "{}")

        repository.actualizarPerfil(5, "Ana", "Rojas", "utp@mpaz.cl")
            .falloCon<AuthException.CorreoYaRegistrado>("Ese correo ya está registrado.")
    }

    @Test
    fun cambiaLaContrasena() = runTest {
        coEvery { api.cambiarPassword(5, CambioPasswordRequest("Mpaz2026", "nueva1234")) } returns Response.success(204, Unit)

        assertTrue(repository.cambiarPassword(5, "Mpaz2026", "nueva1234").isSuccess)
    }

    @Test
    fun cambiarConLaContrasenaActualIncorrectaDevuelveCredencialesInvalidas() = runTest {
        coEvery { api.cambiarPassword(any(), any()) } returns
            error(401, """{"status":401,"mensaje":"La contraseña actual no es correcta"}""")

        repository.cambiarPassword(5, "mala", "nueva1234")
            .falloCon<AuthException.CredencialesInvalidas>("La contraseña actual no es correcta")
    }
}
