package cl.duoc.mpazpro.viewmodel.student

import android.app.Application
import cl.duoc.mpazpro.data.local.preferences.ConfiguracionEvaluacion
import cl.duoc.mpazpro.data.local.preferences.PerfilEstudianteManager
import cl.duoc.mpazpro.data.repository.AppRepository
import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.viewmodel.auth.SesionEnMemoria
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** El saludo del inicio usa el nombre de la cuenta con sesión abierta. */
@OptIn(ExperimentalCoroutinesApi::class)
class StudentHomeSaludoSesionTest : FunSpec({

    val repository = mockk<AppRepository>()
    val martina = Usuario.crear(Rol.ESTUDIANTE, 1, "Martina", "Rojas", "estudiante@mpaz.cl")

    fun crearViewModel(sesion: SesionEnMemoria) =
        StudentHomeViewModel(mockk<Application>(relaxed = true), repository, sesion)

    beforeTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(PerfilEstudianteManager)
        mockkObject(ConfiguracionEvaluacion)
        every { PerfilEstudianteManager.obtenerCurso(any()) } returns "2.° Básico"
        every { PerfilEstudianteManager.hayPerfilGuardado(any()) } returns false
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Estudiante"
        every { ConfiguracionEvaluacion.obtenerParametros(any(), any()) } returns null
        coEvery { repository.contarIntentos(any(), any()) } returns 0
    }

    afterTest {
        Dispatchers.resetMain()
        unmockkAll()
    }

    test("con sesión saluda con el nombre de la cuenta y oculta el aviso de personalizar") {
        val estado = crearViewModel(SesionEnMemoria(martina)).uiState.value

        estado.nombreSesion shouldBe "Martina"
        estado.saludo shouldBe "¡Hola, Martina!"
        estado.mostrarPersonalizarPerfil shouldBe false
    }

    test("el nombre de la sesión tiene prioridad sobre el perfil local") {
        every { PerfilEstudianteManager.hayPerfilGuardado(any()) } returns true
        every { PerfilEstudianteManager.obtenerNombreCompleto(any()) } returns "Ana Mora"

        crearViewModel(SesionEnMemoria(martina)).uiState.value.saludo shouldBe "¡Hola, Martina!"
    }

    test("sin sesión mantiene el saludo neutro y el aviso de personalizar") {
        val estado = crearViewModel(SesionEnMemoria()).uiState.value

        estado.nombreSesion shouldBe null
        estado.saludo shouldBe "¡Hola, estudiante!"
        estado.mostrarPersonalizarPerfil shouldBe true
    }

    test("una cuenta sin nombre usa el texto por defecto") {
        val sinNombre = Usuario.crear(Rol.ESTUDIANTE, 1, "  ", "Rojas", "estudiante@mpaz.cl")

        crearViewModel(SesionEnMemoria(sinNombre)).uiState.value.saludo shouldBe "¡Hola, estudiante!"
    }

    test("recargar conserva el nombre de la sesión y sigue el cambio de cuenta") {
        val sesion = SesionEnMemoria(martina)
        val viewModel = crearViewModel(sesion)

        viewModel.recargar()
        viewModel.uiState.value.saludo shouldBe "¡Hola, Martina!"

        sesion.guardar(martina.conPerfil("Martina Paz", "Rojas", "estudiante@mpaz.cl"))
        viewModel.uiState.value.saludo shouldBe "¡Hola, Martina Paz!"

        sesion.cerrar()
        viewModel.uiState.value.saludo shouldBe "¡Hola, estudiante!"
    }
})
