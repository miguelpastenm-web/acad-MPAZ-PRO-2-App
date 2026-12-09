package cl.duoc.mpazpro.viewmodel.auth

import cl.duoc.mpazpro.data.repository.UsuariosRepository
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<UsuariosRepository>()
    private val docente = Usuario.crear(Rol.DOCENTE, 2, "Pedro", "Lagos", "docente@mpaz.cl")

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun restaurar() = Dispatchers.resetMain()

    private fun crear(sesion: SesionEnMemoria = SesionEnMemoria()) = AuthViewModel(sesion, repository)

    private fun AuthViewModel.completar(correo: String = "docente@mpaz.cl", password: String = "Mpaz2026") {
        onCorreoChange(correo)
        onPasswordChange(password)
    }

    @Test
    fun sinSesionGuardadaPideElLogin() {
        val viewModel = crear()
        assertEquals(EstadoSesion.Cargando, viewModel.sesion.value)

        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(EstadoSesion.SinSesion, viewModel.sesion.value)
    }

    @Test
    fun conSesionGuardadaEntraDirectoAlInicioDelRol() {
        val viewModel = crear(SesionEnMemoria(docente))
        dispatcher.scheduler.advanceUntilIdle()

        val sesion = viewModel.sesion.value as EstadoSesion.Activa
        assertEquals(docente, sesion.usuario)
        assertEquals("inicio_docente", sesion.usuario.rutaInicio())
    }

    @Test
    fun noLlamaAlServidorSiLosCamposSonInvalidos() {
        val viewModel = crear()
        viewModel.completar(correo = "docente", password = "")

        viewModel.iniciarSesion { }
        dispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.login.value
        assertEquals("El correo no tiene un formato válido.", estado.errorCorreo)
        assertEquals("Ingresa tu contraseña.", estado.errorPassword)
        assertFalse(estado.cargando)
        coVerify(exactly = 0) { repository.login(any(), any()) }
    }

    @Test
    fun loginCorrectoGuardaLaSesionYAvisaConElUsuario() {
        val sesion = SesionEnMemoria()
        val viewModel = crear(sesion)
        coEvery { repository.login("docente@mpaz.cl", "Mpaz2026") } returns Result.success(docente)
        var ingresado: Usuario? = null
        viewModel.completar()

        viewModel.iniciarSesion { ingresado = it }
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(docente, ingresado)
        assertEquals(docente, sesion.usuario.value)
        assertEquals(LoginUiState(), viewModel.login.value)
        assertEquals(EstadoSesion.Activa(docente), viewModel.sesion.value)
    }

    @Test
    fun mientrasEsperaMuestraCargaEIgnoraOtroToque() {
        val viewModel = crear()
        val respuesta = CompletableDeferred<Result<Usuario>>()
        coEvery { repository.login(any(), any()) } coAnswers { respuesta.await() }
        viewModel.completar()

        viewModel.iniciarSesion { }
        dispatcher.scheduler.runCurrent()
        assertTrue(viewModel.login.value.cargando)
        viewModel.iniciarSesion { }

        respuesta.complete(Result.success(docente))
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.login(any(), any()) }
        assertFalse(viewModel.login.value.cargando)
    }

    @Test
    fun credencialesInvalidasMuestranElErrorYBorranLaContrasena() {
        val viewModel = crear()
        coEvery { repository.login(any(), any()) } returns Result.failure(AuthException.CredencialesInvalidas())
        viewModel.completar(password = "mala")

        viewModel.iniciarSesion { }
        dispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.login.value
        assertEquals("Correo o contraseña incorrectos.", estado.error)
        assertEquals("", estado.password)
        assertEquals("docente@mpaz.cl", estado.correo)
        assertFalse(estado.cuentaPendiente)
        assertFalse(estado.cargando)
    }

    @Test
    fun cuentaPendienteSeMuestraComoAviso() {
        val viewModel = crear()
        coEvery { repository.login(any(), any()) } returns Result.failure(AuthException.CuentaPendiente())
        viewModel.completar(correo = "luis@mpaz.cl", password = "clave1234")

        viewModel.iniciarSesion { }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.login.value.cuentaPendiente)
        assertEquals("Tu cuenta está pendiente de validación por la UTP.", viewModel.login.value.error)
    }

    @Test
    fun unErrorSinMensajeUsaUnTextoGenerico() {
        val viewModel = crear()
        coEvery { repository.login(any(), any()) } returns Result.failure(RuntimeException())
        viewModel.completar()

        viewModel.iniciarSesion { }
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("No se pudo iniciar sesión.", viewModel.login.value.error)
    }

    @Test
    fun escribirLimpiaLosErroresDelCampo() {
        val viewModel = crear()
        viewModel.iniciarSesion { }
        assertTrue(viewModel.login.value.errorCorreo != null)

        viewModel.onCorreoChange("docente@mpaz.cl")
        viewModel.onPasswordChange("x")

        assertNull(viewModel.login.value.errorCorreo)
        assertNull(viewModel.login.value.errorPassword)
    }

    @Test
    fun alternaMostrarLaContrasena() {
        val viewModel = crear()
        viewModel.alternarMostrarPassword()
        assertTrue(viewModel.login.value.mostrarPassword)
        viewModel.alternarMostrarPassword()
        assertFalse(viewModel.login.value.mostrarPassword)
    }

    @Test
    fun cerrarSesionBorraLaSesionYAvisa() {
        val sesion = SesionEnMemoria(docente)
        val viewModel = crear(sesion)
        var cerrada = false

        viewModel.cerrarSesion { cerrada = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(cerrada)
        assertNull(sesion.usuario.value)
        assertEquals(EstadoSesion.SinSesion, viewModel.sesion.value)
    }
}
