package cl.duoc.mpazpro.viewmodel.apoderado

import cl.duoc.mpazpro.data.remote.ContenidosApi
import cl.duoc.mpazpro.data.remote.ResultadosApi
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.remote.dto.ResultadoDto
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import cl.duoc.mpazpro.data.repository.VinculosRepository
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.viewmodel.auth.SesionEnMemoria
import cl.duoc.mpazpro.viewmodel.teacher.EstadoRendimiento
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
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
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class ProgresoEstudianteViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val vinculos = mockk<VinculosRepository>()
    private val resultadosApi = mockk<ResultadosApi>()
    private val contenidosApi = mockk<ContenidosApi>()
    private val apoderado = Usuario.crear(Rol.APODERADO, 4, "Luis", "Paz", "apoderado@mpaz.cl")
    private val sofia = Usuario.crear(Rol.ESTUDIANTE, 1, "Sofía", "Muñoz", "estudiante@mpaz.cl")

    private val lenguaje1 = ObjetivoDto(10, 1, "LE02 OA 01", "Leer en voz alta", true)
    private val lenguaje2 = ObjetivoDto(11, 1, "LE02 OA 02", "Comprender textos", true)
    private val matematica = ObjetivoDto(20, 2, "MA02 OA 01", "Contar hasta 100", true)
    private val ciencias = ObjetivoDto(30, 3, "CN02 OA 01", "Seres vivos", true)
    private val noAutorizado = ObjetivoDto(40, 4, "HI02 OA 01", "Familia", false)
    private val noAutorizadoConResultados = ObjetivoDto(41, 4, "HI02 OA 02", "Barrio", false)

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun restaurar() = Dispatchers.resetMain()

    private fun crear(usuario: Usuario? = apoderado) = ProgresoEstudianteViewModel(
        SesionEnMemoria(usuario),
        vinculos,
        ResultadosRemoteRepository(resultadosApi),
        ContenidosRemoteRepository(contenidosApi)
    )

    private fun resultado(oaId: Int) = ResultadoDto(null, 1, oaId, 80, 1, 0L)

    private fun conVinculoYObjetivos() {
        coEvery { vinculos.estudiantesVinculados(4) } returns Result.success(listOf(sofia))
        coEvery { contenidosApi.listarObjetivos() } returns Response.success(
            listOf(matematica, lenguaje2, lenguaje1, ciencias, noAutorizado, noAutorizadoConResultados)
        )
    }

    private fun ProgresoEstudianteViewModel.cargarYEsperar() {
        cargar(1)
        dispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun agrupaPorAsignaturaYUsaLaReglaDelDocente() {
        conVinculoYObjetivos()
        coEvery { resultadosApi.listar(1, null) } returns
            Response.success(listOf(resultado(10), resultado(10), resultado(11), resultado(20), resultado(41)))
        coEvery { resultadosApi.aprobacion(1, 10) } returns Response.success(AprobacionDto(1, 10, 2, 85.0, true))
        coEvery { resultadosApi.aprobacion(1, 11) } returns Response.success(AprobacionDto(1, 11, 1, 70.0, false))
        coEvery { resultadosApi.aprobacion(1, 20) } returns Response.success(AprobacionDto(1, 20, 3, 40.0, false))
        coEvery { resultadosApi.aprobacion(1, 41) } returns Response.success(AprobacionDto(1, 41, 2, 90.0, true))
        val viewModel = crear()

        viewModel.cargarYEsperar()

        val estado = viewModel.estado.value
        assertEquals(sofia, estado.estudiante)
        assertNull(estado.error)
        assertNull(estado.aviso)
        assertEquals(listOf(1, 2, 3, 4), estado.asignaturas.map { it.asignaturaId })
        assertEquals("Lenguaje y Comunicación", estado.asignaturas[0].nombre)

        val lenguaje = estado.asignaturas[0]
        assertEquals(listOf("LE02 OA 01", "LE02 OA 02"), lenguaje.objetivos.map { it.objetivo.codigoMineduc })
        assertEquals(EstadoRendimiento.LOGRADO, lenguaje.objetivos[0].estado)
        assertEquals(EstadoRendimiento.EN_PROCESO, lenguaje.objetivos[1].estado)
        assertEquals(1, lenguaje.logrados)
        assertEquals(EstadoRendimiento.REFUERZO, estado.asignaturas[1].objetivos.single().estado)

        // Sin resultados queda en proceso sin consultar la aprobación.
        val sinResultados = estado.asignaturas[2].objetivos.single()
        assertEquals(EstadoRendimiento.EN_PROCESO, sinResultados.estado)
        assertEquals(0, sinResultados.aprobacion?.intentos)
        coVerify(exactly = 0) { resultadosApi.aprobacion(1, 30) }

        // Un objetivo no autorizado solo aparece si el estudiante ya tiene resultados en él.
        assertEquals(listOf(41), estado.asignaturas[3].objetivos.map { it.objetivo.id })
    }

    @Test
    fun sinMsResultadosMuestraLosObjetivosSinRendimientoYUnAviso() {
        conVinculoYObjetivos()
        coEvery { resultadosApi.listar(1, null) } throws IOException("Connection refused")
        val viewModel = crear()

        viewModel.cargarYEsperar()

        val estado = viewModel.estado.value
        assertNull(estado.error)
        assertEquals(
            "No se pudo conectar con ms-resultados. Se muestran los objetivos sin rendimiento.",
            estado.aviso
        )
        assertTrue(estado.asignaturas.flatMap { it.objetivos }.all { it.estado == EstadoRendimiento.SIN_DATOS })
    }

    @Test
    fun siFallaLaAprobacionDeUnObjetivoAvisaQueFaltanDatos() {
        conVinculoYObjetivos()
        coEvery { resultadosApi.listar(1, null) } returns Response.success(listOf(resultado(10)))
        coEvery { resultadosApi.aprobacion(1, 10) } throws IOException("timeout")
        val viewModel = crear()

        viewModel.cargarYEsperar()

        val estado = viewModel.estado.value
        assertEquals("Algunos objetivos no tienen rendimiento disponible por ahora.", estado.aviso)
        assertEquals(EstadoRendimiento.SIN_DATOS, estado.asignaturas[0].objetivos[0].estado)
    }

    @Test
    fun sinMsContenidosMuestraUnErrorClaro() {
        coEvery { vinculos.estudiantesVinculados(4) } returns Result.success(listOf(sofia))
        coEvery { contenidosApi.listarObjetivos() } throws IOException("Connection refused")
        val viewModel = crear()

        viewModel.cargarYEsperar()

        assertEquals("No se pudo conectar con ms-contenidos.", viewModel.estado.value.error)
        assertEquals(sofia, viewModel.estado.value.estudiante)
    }

    @Test
    fun noMuestraElProgresoDeUnEstudianteNoVinculado() {
        coEvery { vinculos.estudiantesVinculados(4) } returns Result.success(emptyList())
        val viewModel = crear()

        viewModel.cargarYEsperar()

        assertEquals("Este estudiante no está vinculado a tu cuenta.", viewModel.estado.value.error)
        coVerify(exactly = 0) { contenidosApi.listarObjetivos() }
    }

    @Test
    fun siNoSePuedeVerificarElVinculoMuestraElError() {
        coEvery { vinculos.estudiantesVinculados(4) } returns Result.failure(AuthException.SinConexion())
        val viewModel = crear()

        viewModel.cargarYEsperar()

        assertEquals("No se pudo conectar con ms-usuarios. Revisa que esté encendido.", viewModel.estado.value.error)
    }

    @Test
    fun unFalloSinMensajeAlVerificarUsaUnTextoGenerico() {
        coEvery { vinculos.estudiantesVinculados(4) } returns Result.failure(RuntimeException())
        val viewModel = crear()

        viewModel.cargarYEsperar()

        assertEquals("No se pudo verificar el vínculo.", viewModel.estado.value.error)
    }

    @Test
    fun sinElPermisoNoConsultaNada() {
        val docente = Usuario.crear(Rol.DOCENTE, 2, "Pedro", "Lagos", "docente@mpaz.cl")
        val viewModel = crear(docente)

        viewModel.cargarYEsperar()

        assertEquals("Tu cuenta no tiene permiso para ver el progreso de estudiantes.", viewModel.estado.value.error)
        coVerify(exactly = 0) { vinculos.estudiantesVinculados(any()) }
    }

    @Test
    fun ignoraOtraCargaMientrasEspera() {
        val respuesta = CompletableDeferred<Result<List<Usuario>>>()
        coEvery { vinculos.estudiantesVinculados(4) } coAnswers { respuesta.await() }
        val viewModel = crear()

        viewModel.cargar(1)
        dispatcher.scheduler.runCurrent()
        assertTrue(viewModel.estado.value.cargando)
        viewModel.cargar(1)
        respuesta.complete(Result.success(emptyList()))
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.estado.value.cargando)
        coVerify(exactly = 1) { vinculos.estudiantesVinculados(4) }
    }
}
