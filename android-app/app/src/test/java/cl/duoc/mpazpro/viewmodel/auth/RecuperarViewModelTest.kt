package cl.duoc.mpazpro.viewmodel.auth

import cl.duoc.mpazpro.data.repository.CodigoRecuperacion
import cl.duoc.mpazpro.data.repository.UsuariosRepository
import cl.duoc.mpazpro.domain.usuario.AuthException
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<UsuariosRepository>()
    private val viewModel = RecuperarViewModel(repository)

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun restaurar() = Dispatchers.resetMain()

    private fun llegarAlPasoDelCodigo() {
        coEvery { repository.solicitarCodigo("ana@mpaz.cl") } returns Result.success(CodigoRecuperacion("042913", 10))
        viewModel.onCorreoChange("ana@mpaz.cl")
        viewModel.solicitarCodigo()
        dispatcher.scheduler.advanceUntilIdle()
    }

    private fun completarCodigo(codigo: String = "042913", password: String = "nueva1234", confirmacion: String = password) {
        viewModel.onCodigoChange(codigo)
        viewModel.onPasswordChange(password)
        viewModel.onConfirmacionChange(confirmacion)
    }

    @Test
    fun correoInvalidoNoPideElCodigo() {
        viewModel.onCorreoChange("ana")
        viewModel.solicitarCodigo()

        assertEquals("El correo no tiene un formato válido.", viewModel.estado.value.errorCorreo)
        coVerify(exactly = 0) { repository.solicitarCodigo(any()) }
    }

    @Test
    fun conElCodigoPasaAlSegundoPasoYLoMuestra() {
        llegarAlPasoDelCodigo()

        val estado = viewModel.estado.value
        assertEquals(PasoRecuperacion.CODIGO, estado.paso)
        assertEquals("042913", estado.codigoSimulado)
        assertEquals(10, estado.minutosVigencia)
    }

    @Test
    fun cuentaInexistenteMuestraElErrorYSigueEnElPrimerPaso() {
        coEvery { repository.solicitarCodigo(any()) } returns
            Result.failure(AuthException.Rechazada("No existe una cuenta con ese correo"))
        viewModel.onCorreoChange("nadie@mpaz.cl")

        viewModel.solicitarCodigo()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(PasoRecuperacion.CORREO, viewModel.estado.value.paso)
        assertEquals("No existe una cuenta con ese correo", viewModel.estado.value.error)
    }

    @Test
    fun validaCodigoYContrasenasAntesDeEnviar() {
        llegarAlPasoDelCodigo()
        completarCodigo(codigo = "12", password = "corta", confirmacion = "otra")

        viewModel.restablecer()

        val estado = viewModel.estado.value
        assertEquals("El código tiene 6 dígitos.", estado.errorCodigo)
        assertEquals("Debe tener al menos 8 caracteres, con una letra y un número.", estado.errorPassword)
        assertEquals("Las contraseñas no coinciden.", estado.errorConfirmacion)
        coVerify(exactly = 0) { repository.restablecer(any(), any(), any()) }
    }

    @Test
    fun restableceYTermina() {
        llegarAlPasoDelCodigo()
        coEvery { repository.restablecer("ana@mpaz.cl", "042913", "nueva1234") } returns Result.success(Unit)
        completarCodigo()

        viewModel.restablecer()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(PasoRecuperacion.LISTO, viewModel.estado.value.paso)
    }

    @Test
    fun codigoVencidoMuestraElError() {
        llegarAlPasoDelCodigo()
        coEvery { repository.restablecer(any(), any(), any()) } returns Result.failure(AuthException.CodigoInvalido())
        completarCodigo()

        viewModel.restablecer()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(PasoRecuperacion.CODIGO, viewModel.estado.value.paso)
        assertEquals("El código no es válido o ya venció.", viewModel.estado.value.error)
    }

    @Test
    fun unErrorSinMensajeUsaUnTextoGenerico() {
        llegarAlPasoDelCodigo()
        coEvery { repository.restablecer(any(), any(), any()) } returns Result.failure(RuntimeException())
        completarCodigo()

        viewModel.restablecer()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("No se pudo completar la operación.", viewModel.estado.value.error)
    }

    @Test
    fun ignoraOtroToqueMientrasEspera() {
        coEvery { repository.solicitarCodigo(any()) } returns Result.success(CodigoRecuperacion("042913", 10))
        viewModel.onCorreoChange("ana@mpaz.cl")
        viewModel.solicitarCodigo()
        viewModel.solicitarCodigo()
        dispatcher.scheduler.advanceUntilIdle()

        coEvery { repository.restablecer(any(), any(), any()) } returns Result.success(Unit)
        completarCodigo()
        viewModel.restablecer()
        viewModel.restablecer()
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.solicitarCodigo(any()) }
        coVerify(exactly = 1) { repository.restablecer(any(), any(), any()) }
    }

    @Test
    fun volverAlCorreoConservaElCorreoYBorraElResto() {
        llegarAlPasoDelCodigo()
        completarCodigo()

        viewModel.volverAlCorreo()

        val estado = viewModel.estado.value
        assertEquals(RecuperarUiState(correo = "ana@mpaz.cl"), estado)
        assertNull(estado.codigoSimulado)
    }
}
