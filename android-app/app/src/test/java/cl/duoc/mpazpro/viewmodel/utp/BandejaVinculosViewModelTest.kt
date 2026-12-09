package cl.duoc.mpazpro.viewmodel.utp

import cl.duoc.mpazpro.data.repository.VinculosRepository
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.EstadoVinculo
import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.domain.usuario.Vinculo
import cl.duoc.mpazpro.viewmodel.auth.SesionEnMemoria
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
class BandejaVinculosViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<VinculosRepository>()
    private val utp = Usuario.crear(Rol.UTP, 3, "Clara", "Soto", "utp@mpaz.cl")
    private val luis = Vinculo(5, 9, "Luis Paz", 1, "Sofía Muñoz", "estudiante@mpaz.cl", EstadoVinculo.PENDIENTE, 100L)
    private val marta = Vinculo(6, 10, "Marta Gil", 2, "Ana Rojas", "ana@mpaz.cl", EstadoVinculo.PENDIENTE, 200L)

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun restaurar() = Dispatchers.resetMain()

    private fun crear(usuario: Usuario? = utp): BandejaVinculosViewModel {
        val viewModel = BandejaVinculosViewModel(SesionEnMemoria(usuario), repository)
        dispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    @Test
    fun cargaLasSolicitudesPendientes() {
        coEvery { repository.pendientes() } returns Result.success(listOf(luis, marta))

        val estado = crear().estado.value

        assertEquals(listOf(luis, marta), estado.pendientes)
        assertFalse(estado.cargando)
        assertFalse(estado.sinPermiso)
    }

    @Test
    fun sinElPermisoNoConsultaNiResuelve() {
        val apoderado = Usuario.crear(Rol.APODERADO, 9, "Luis", "Paz", "apoderado@mpaz.cl")
        val viewModel = crear(apoderado)

        viewModel.cargar()
        viewModel.aprobar(luis)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.estado.value.sinPermiso)
        assertTrue(crear(null).estado.value.sinPermiso)
        coVerify(exactly = 0) { repository.pendientes() }
        coVerify(exactly = 0) { repository.aprobar(any()) }
    }

    @Test
    fun siElServidorFallaMuestraElError() {
        coEvery { repository.pendientes() } returns Result.failure(AuthException.SinConexion())

        assertEquals("No se pudo conectar con ms-usuarios. Revisa que esté encendido.", crear().estado.value.error)
    }

    @Test
    fun unErrorSinMensajeUsaUnTextoGenerico() {
        coEvery { repository.pendientes() } returns Result.failure(RuntimeException())

        assertEquals("No se pudieron cargar las solicitudes.", crear().estado.value.error)
    }

    @Test
    fun aprobarQuitaLaSolicitudAvisaYRefresca() {
        coEvery { repository.pendientes() } returnsMany listOf(Result.success(listOf(luis, marta)), Result.success(listOf(marta)))
        coEvery { repository.aprobar(5) } returns Result.success(luis.copy(estado = EstadoVinculo.APROBADO))
        val viewModel = crear()

        viewModel.aprobar(luis)
        assertEquals(5, viewModel.estado.value.procesandoId)
        dispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.estado.value
        assertNull(estado.procesandoId)
        assertEquals(listOf(marta), estado.pendientes)
        assertEquals("Aprobaste el vínculo de Luis Paz con Sofía Muñoz.", estado.mensaje)
        coVerify(exactly = 2) { repository.pendientes() }

        viewModel.descartarMensaje()
        assertNull(viewModel.estado.value.mensaje)
    }

    @Test
    fun rechazarPideConfirmacion() {
        coEvery { repository.pendientes() } returns Result.success(listOf(luis, marta))
        coEvery { repository.rechazar(6) } returns Result.success(marta.copy(estado = EstadoVinculo.RECHAZADO))
        val viewModel = crear()

        viewModel.pedirRechazo(marta)
        assertEquals(marta, viewModel.estado.value.porRechazar)
        coVerify(exactly = 0) { repository.rechazar(any()) }

        viewModel.confirmarRechazo()
        dispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.estado.value.porRechazar)
        assertEquals("Rechazaste el vínculo de Marta Gil con Ana Rojas.", viewModel.estado.value.mensaje)
        coVerify(exactly = 1) { repository.rechazar(6) }
    }

    @Test
    fun cancelarElRechazoNoLlamaAlServidor() {
        coEvery { repository.pendientes() } returns Result.success(listOf(luis))
        val viewModel = crear()

        viewModel.pedirRechazo(luis)
        viewModel.cancelarRechazo()
        viewModel.confirmarRechazo()
        dispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.estado.value.porRechazar)
        coVerify(exactly = 0) { repository.rechazar(any()) }
    }

    @Test
    fun siLaSolicitudYaFueResueltaMuestraElErrorYRefresca() {
        coEvery { repository.pendientes() } returnsMany listOf(Result.success(listOf(luis)), Result.success(emptyList()))
        coEvery { repository.aprobar(5) } returns Result.failure(AuthException.Rechazada("El vínculo ya fue rechazado"))
        val viewModel = crear()

        viewModel.aprobar(luis)
        dispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.estado.value
        assertEquals("El vínculo ya fue rechazado", estado.error)
        assertTrue(estado.pendientes.isEmpty())
        assertNull(estado.procesandoId)
    }

    @Test
    fun unFalloSinMensajeAlResolverUsaUnTextoGenerico() {
        coEvery { repository.pendientes() } returns Result.success(listOf(luis))
        coEvery { repository.aprobar(5) } returns Result.failure(RuntimeException())
        val viewModel = crear()

        viewModel.aprobar(luis)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("No se pudo actualizar la solicitud.", viewModel.estado.value.error)
    }

    @Test
    fun noResuelveDosSolicitudesALaVez() {
        coEvery { repository.pendientes() } returns Result.success(listOf(luis, marta))
        val respuesta = CompletableDeferred<Result<Vinculo>>()
        coEvery { repository.aprobar(5) } coAnswers { respuesta.await() }
        val viewModel = crear()

        viewModel.aprobar(luis)
        dispatcher.scheduler.runCurrent()
        viewModel.aprobar(marta)
        respuesta.complete(Result.success(luis))
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.aprobar(any()) }
    }
}
