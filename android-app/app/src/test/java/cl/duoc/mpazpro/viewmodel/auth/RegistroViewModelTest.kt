package cl.duoc.mpazpro.viewmodel.auth

import cl.duoc.mpazpro.data.repository.RegistroApoderado
import cl.duoc.mpazpro.data.repository.UsuariosRepository
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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
class RegistroViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<UsuariosRepository>()
    private val viewModel = RegistroViewModel(repository)
    private val apoderado = Usuario.crear(Rol.APODERADO, 9, "Luis", "Paz", "luis@mpaz.cl")

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun restaurar() = Dispatchers.resetMain()

    private fun completar(correoEstudiante: String = "estudiante@mpaz.cl") {
        viewModel.onCambio(CampoRegistro.NOMBRE, "Luis")
        viewModel.onCambio(CampoRegistro.APELLIDO, "Paz")
        viewModel.onCambio(CampoRegistro.CORREO, "luis@mpaz.cl")
        viewModel.onCambio(CampoRegistro.PASSWORD, "clave1234")
        viewModel.onCambio(CampoRegistro.CONFIRMACION, "clave1234")
        viewModel.onCambio(CampoRegistro.CORREO_ESTUDIANTE, correoEstudiante)
    }

    @Test
    fun formularioVacioMarcaTodosLosCampos() {
        viewModel.registrar()

        assertEquals(CampoRegistro.entries.toSet(), viewModel.estado.value.errores.keys)
        coVerify(exactly = 0) { repository.registrarApoderado(any()) }
    }

    @Test
    fun validaFormatoDeContrasenaYConfirmacion() {
        completar()
        viewModel.onCambio(CampoRegistro.PASSWORD, "corta")
        viewModel.onCambio(CampoRegistro.CONFIRMACION, "otra")

        viewModel.registrar()

        val errores = viewModel.estado.value.errores
        assertEquals("Debe tener al menos 8 caracteres, con una letra y un número.", errores[CampoRegistro.PASSWORD])
        assertEquals("Las contraseñas no coinciden.", errores[CampoRegistro.CONFIRMACION])
        assertEquals(2, errores.size)
    }

    @Test
    fun elCorreoDelEstudianteDebeSerDistintoAlDelApoderado() {
        completar(correoEstudiante = "LUIS@mpaz.cl")

        viewModel.registrar()

        assertEquals(
            "El correo del estudiante debe ser distinto al tuyo.",
            viewModel.estado.value.errores[CampoRegistro.CORREO_ESTUDIANTE]
        )
    }

    @Test
    fun corregirUnCampoQuitaSoloSuError() {
        viewModel.registrar()
        viewModel.onCambio(CampoRegistro.NOMBRE, "Luis")

        assertFalse(CampoRegistro.NOMBRE in viewModel.estado.value.errores)
        assertTrue(CampoRegistro.APELLIDO in viewModel.estado.value.errores)
    }

    @Test
    fun registroExitosoQuedaPendienteDeLaUtp() {
        val esperado = RegistroApoderado("Luis", "Paz", "luis@mpaz.cl", "clave1234", "estudiante@mpaz.cl")
        coEvery { repository.registrarApoderado(esperado) } returns Result.success(apoderado)
        completar()

        viewModel.registrar()
        assertTrue(viewModel.estado.value.cargando)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.estado.value.registrado)
        assertFalse(viewModel.estado.value.cargando)
        assertNull(viewModel.estado.value.error)

        viewModel.registrar()
        dispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { repository.registrarApoderado(any()) }
    }

    @Test
    fun correoRepetidoMuestraElError() {
        coEvery { repository.registrarApoderado(any()) } returns
            Result.failure(AuthException.CorreoYaRegistrado("El correo luis@mpaz.cl ya está registrado"))
        completar()

        viewModel.registrar()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("El correo luis@mpaz.cl ya está registrado", viewModel.estado.value.error)
        assertFalse(viewModel.estado.value.registrado)
    }

    @Test
    fun unErrorSinMensajeUsaUnTextoGenerico() {
        coEvery { repository.registrarApoderado(any()) } returns Result.failure(RuntimeException())
        completar()

        viewModel.registrar()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("No se pudo crear la cuenta.", viewModel.estado.value.error)
    }

    @Test
    fun ignoraOtroToqueMientrasEspera() {
        coEvery { repository.registrarApoderado(any()) } returns Result.success(apoderado)
        completar()

        viewModel.registrar()
        viewModel.registrar()
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.registrarApoderado(any()) }
    }

    @Test
    fun alternaMostrarLaContrasena() {
        viewModel.alternarMostrarPassword()
        assertTrue(viewModel.estado.value.mostrarPassword)
    }
}
