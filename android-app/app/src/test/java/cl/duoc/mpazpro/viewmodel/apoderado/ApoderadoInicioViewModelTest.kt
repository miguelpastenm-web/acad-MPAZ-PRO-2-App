package cl.duoc.mpazpro.viewmodel.apoderado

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
class ApoderadoInicioViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<VinculosRepository>()
    private val apoderado = Usuario.crear(Rol.APODERADO, 4, "Luis", "Paz", "apoderado@mpaz.cl")
    private val sofia = Usuario.crear(Rol.ESTUDIANTE, 1, "Sofía", "Muñoz", "estudiante@mpaz.cl")
    private val ana = Usuario.crear(Rol.ESTUDIANTE, 2, "Ana", "Rojas", "ana@mpaz.cl")

    private fun vinculo(id: Int, estado: EstadoVinculo, fecha: Long?) =
        Vinculo(id, 4, "Luis Paz", id, "Estudiante $id", "e$id@mpaz.cl", estado, fecha)

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun restaurar() = Dispatchers.resetMain()

    private fun crear(usuario: Usuario? = apoderado): ApoderadoInicioViewModel {
        val viewModel = ApoderadoInicioViewModel(SesionEnMemoria(usuario), repository)
        dispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    private fun conDatos() {
        coEvery { repository.estudiantesVinculados(4) } returns Result.success(listOf(sofia, ana))
        coEvery { repository.solicitudesDeApoderado(4) } returns Result.success(
            listOf(
                vinculo(1, EstadoVinculo.APROBADO, 10L),
                vinculo(5, EstadoVinculo.RECHAZADO, 20L),
                vinculo(6, EstadoVinculo.PENDIENTE, 30L),
                vinculo(7, EstadoVinculo.PENDIENTE, null)
            )
        )
    }

    @Test
    fun cargaEstudiantesOrdenadosYSoloLasSolicitudesNoAprobadas() {
        conDatos()

        val estado = crear().estado.value

        assertEquals(apoderado, estado.apoderado)
        assertEquals(listOf(ana, sofia), estado.estudiantes)
        assertEquals(listOf(6, 5, 7), estado.solicitudes.map { it.id })
        assertFalse(estado.cargando)
        assertNull(estado.error)
    }

    @Test
    fun sinElPermisoNoConsultaNada() {
        val docente = Usuario.crear(Rol.DOCENTE, 2, "Pedro", "Lagos", "docente@mpaz.cl")

        assertTrue(crear(docente).estado.value.sinPermiso)
        assertTrue(crear(null).estado.value.sinPermiso)
        coVerify(exactly = 0) { repository.estudiantesVinculados(any()) }
    }

    @Test
    fun siElServidorFallaMuestraElErrorYConservaLoAnterior() {
        conDatos()
        val viewModel = crear()
        coEvery { repository.estudiantesVinculados(4) } returns Result.failure(AuthException.SinConexion())

        viewModel.cargar()
        dispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.estado.value
        assertEquals("No se pudo conectar con ms-usuarios. Revisa que esté encendido.", estado.error)
        assertEquals(listOf(ana, sofia), estado.estudiantes)
        assertEquals(3, estado.solicitudes.size)
    }

    @Test
    fun unErrorSinMensajeUsaUnTextoGenerico() {
        coEvery { repository.estudiantesVinculados(4) } returns Result.success(emptyList())
        coEvery { repository.solicitudesDeApoderado(4) } returns Result.failure(RuntimeException())

        assertEquals("No se pudieron cargar tus estudiantes.", crear().estado.value.error)
    }

    @Test
    fun noRepiteLaConsultaMientrasCarga() {
        conDatos()
        val viewModel = crear()

        viewModel.cargar()
        viewModel.cargar()
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 2) { repository.estudiantesVinculados(4) }
    }

    @Test
    fun abreYCierraElFormularioDeSolicitud() {
        conDatos()
        val viewModel = crear()

        viewModel.abrirSolicitud()
        viewModel.onCorreoSolicitudChange("tomas@mpaz.cl")
        assertTrue(viewModel.estado.value.mostrarSolicitud)
        assertEquals("tomas@mpaz.cl", viewModel.estado.value.correoSolicitud)

        viewModel.cerrarSolicitud()
        assertFalse(viewModel.estado.value.mostrarSolicitud)
    }

    @Test
    fun validaElCorreoDelEstudianteAntesDeEnviar() {
        conDatos()
        val viewModel = crear()
        viewModel.abrirSolicitud()

        viewModel.solicitarVinculo()
        assertEquals("Ingresa el correo del estudiante.", viewModel.estado.value.errorCorreoSolicitud)

        viewModel.onCorreoSolicitudChange("APODERADO@mpaz.cl")
        viewModel.solicitarVinculo()
        assertEquals("El correo del estudiante debe ser distinto al tuyo.", viewModel.estado.value.errorCorreoSolicitud)

        coVerify(exactly = 0) { repository.solicitarVinculo(any(), any()) }
    }

    @Test
    fun enviarLaSolicitudCierraElFormularioAvisaYRecarga() {
        conDatos()
        val viewModel = crear()
        coEvery { repository.solicitarVinculo(4, "tomas@mpaz.cl") } returns
            Result.success(vinculo(8, EstadoVinculo.PENDIENTE, 40L))
        viewModel.abrirSolicitud()
        viewModel.onCorreoSolicitudChange("tomas@mpaz.cl")

        viewModel.solicitarVinculo()
        assertTrue(viewModel.estado.value.enviando)
        viewModel.solicitarVinculo()
        dispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.estado.value
        assertFalse(estado.mostrarSolicitud)
        assertFalse(estado.enviando)
        assertEquals("Solicitud enviada. La UTP debe aprobarla para que veas el progreso.", estado.mensaje)
        coVerify(exactly = 1) { repository.solicitarVinculo(any(), any()) }
        coVerify(exactly = 2) { repository.solicitudesDeApoderado(4) }

        viewModel.descartarMensaje()
        assertNull(viewModel.estado.value.mensaje)
    }

    @Test
    fun unaSolicitudRechazadaPorElServidorMuestraElMotivoEnElCampo() {
        conDatos()
        val viewModel = crear()
        coEvery { repository.solicitarVinculo(any(), any()) } returns
            Result.failure(AuthException.Rechazada("No existe un estudiante con ese correo"))
        viewModel.abrirSolicitud()
        viewModel.onCorreoSolicitudChange("nadie@mpaz.cl")

        viewModel.solicitarVinculo()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("No existe un estudiante con ese correo", viewModel.estado.value.errorCorreoSolicitud)
        assertTrue(viewModel.estado.value.mostrarSolicitud)
    }

    @Test
    fun unFalloSinMensajeAlSolicitarUsaUnTextoGenerico() {
        conDatos()
        val viewModel = crear()
        coEvery { repository.solicitarVinculo(any(), any()) } returns Result.failure(RuntimeException())
        viewModel.onCorreoSolicitudChange("tomas@mpaz.cl")

        viewModel.solicitarVinculo()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("No se pudo enviar la solicitud.", viewModel.estado.value.errorCorreoSolicitud)
    }
}
