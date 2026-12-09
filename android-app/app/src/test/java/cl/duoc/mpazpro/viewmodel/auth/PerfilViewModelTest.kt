package cl.duoc.mpazpro.viewmodel.auth

import cl.duoc.mpazpro.data.repository.UsuariosRepository
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.domain.usuario.UsuarioEstudiante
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
class PerfilViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<UsuariosRepository>()
    private val estudiante = Usuario.crear(Rol.ESTUDIANTE, 1, "Sofía", "Muñoz", "estudiante@mpaz.cl")

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun restaurar() = Dispatchers.resetMain()

    private fun crear(sesion: SesionEnMemoria = SesionEnMemoria(estudiante)): PerfilViewModel {
        val viewModel = PerfilViewModel(sesion, repository)
        dispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    @Test
    fun cargaLosDatosDeLaSesion() {
        val estado = crear().estado.value

        assertEquals(estudiante, estado.usuario)
        assertEquals("Sofía", estado.nombre)
        assertEquals("Muñoz", estado.apellido)
        assertEquals("estudiante@mpaz.cl", estado.correo)
        assertFalse(estado.perfilModificado)
    }

    @Test
    fun sinSesionNoHaceNada() {
        val viewModel = crear(SesionEnMemoria())

        viewModel.guardarPerfil()
        viewModel.cambiarPassword()
        dispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.estado.value.usuario)
        assertFalse(viewModel.estado.value.perfilModificado)
        coVerify(exactly = 0) { repository.actualizarPerfil(any(), any(), any(), any()) }
        coVerify(exactly = 0) { repository.cambiarPassword(any(), any(), any()) }
    }

    @Test
    fun detectaCambiosSinGuardar() {
        val viewModel = crear()
        viewModel.onApellidoChange("Muñoz Díaz")
        assertTrue(viewModel.estado.value.perfilModificado)
        viewModel.onApellidoChange("Muñoz")
        viewModel.onCorreoChange("ESTUDIANTE@mpaz.cl")
        assertFalse(viewModel.estado.value.perfilModificado)
    }

    @Test
    fun validaLosDatosAntesDeGuardar() {
        val viewModel = crear()
        viewModel.onNombreChange(" ")
        viewModel.onApellidoChange("x".repeat(61))
        viewModel.onCorreoChange("sin-arroba")

        viewModel.guardarPerfil()

        val estado = viewModel.estado.value
        assertEquals("Ingresa tu nombre.", estado.errorNombre)
        assertEquals("El apellido admite hasta 60 caracteres.", estado.errorApellido)
        assertEquals("El correo no tiene un formato válido.", estado.errorCorreo)
        coVerify(exactly = 0) { repository.actualizarPerfil(any(), any(), any(), any()) }
    }

    @Test
    fun guardarActualizaElServidorYLaSesion() {
        val sesion = SesionEnMemoria(estudiante)
        val viewModel = crear(sesion)
        val editado = estudiante.conPerfil("Sofía", "Muñoz Díaz", "estudiante@mpaz.cl")
        coEvery { repository.actualizarPerfil(1, "Sofía", "Muñoz Díaz", "estudiante@mpaz.cl") } returns Result.success(editado)
        viewModel.onApellidoChange("Muñoz Díaz")

        viewModel.guardarPerfil()
        dispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.estado.value
        assertEquals("Perfil actualizado.", estado.mensaje)
        assertEquals(editado, estado.usuario)
        assertEquals(editado, sesion.usuario.value)
        assertTrue(sesion.usuario.value is UsuarioEstudiante)
        assertFalse(estado.cargando)
    }

    @Test
    fun correoAjenoMuestraElError() {
        val viewModel = crear()
        coEvery { repository.actualizarPerfil(any(), any(), any(), any()) } returns
            Result.failure(AuthException.CorreoYaRegistrado("El correo utp@mpaz.cl ya está registrado"))
        viewModel.onCorreoChange("utp@mpaz.cl")

        viewModel.guardarPerfil()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("El correo utp@mpaz.cl ya está registrado", viewModel.estado.value.error)
        assertNull(viewModel.estado.value.mensaje)
    }

    @Test
    fun validaElCambioDeContrasena() {
        val viewModel = crear()
        viewModel.cambiarPassword()
        assertEquals("Ingresa tu contraseña.", viewModel.estado.value.errorPasswordActual)
        assertEquals("Ingresa una contraseña.", viewModel.estado.value.errorPasswordNueva)
        assertEquals("Repite la contraseña.", viewModel.estado.value.errorConfirmacion)

        viewModel.onPasswordActualChange("Mpaz2026")
        viewModel.onPasswordNuevaChange("Mpaz2026")
        viewModel.onConfirmacionChange("Mpaz2026")
        viewModel.cambiarPassword()

        assertEquals("La nueva contraseña debe ser distinta a la actual.", viewModel.estado.value.errorPasswordNueva)
        coVerify(exactly = 0) { repository.cambiarPassword(any(), any(), any()) }
    }

    @Test
    fun cambiaLaContrasenaYLimpiaLosCampos() {
        val viewModel = crear()
        coEvery { repository.cambiarPassword(1, "Mpaz2026", "nueva1234") } returns Result.success(Unit)
        viewModel.onPasswordActualChange("Mpaz2026")
        viewModel.onPasswordNuevaChange("nueva1234")
        viewModel.onConfirmacionChange("nueva1234")

        viewModel.cambiarPassword()
        dispatcher.scheduler.advanceUntilIdle()

        val estado = viewModel.estado.value
        assertEquals("Contraseña actualizada.", estado.mensaje)
        assertEquals("", estado.passwordActual)
        assertEquals("", estado.passwordNueva)
        assertEquals("", estado.confirmacion)
    }

    @Test
    fun contrasenaActualIncorrectaMuestraElError() {
        val viewModel = crear()
        coEvery { repository.cambiarPassword(any(), any(), any()) } returns
            Result.failure(AuthException.CredencialesInvalidas("La contraseña actual no es correcta"))
        viewModel.onPasswordActualChange("mala")
        viewModel.onPasswordNuevaChange("nueva1234")
        viewModel.onConfirmacionChange("nueva1234")

        viewModel.cambiarPassword()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("La contraseña actual no es correcta", viewModel.estado.value.error)
    }

    @Test
    fun unErrorSinMensajeUsaUnTextoGenerico() {
        val viewModel = crear()
        coEvery { repository.cambiarPassword(any(), any(), any()) } returns Result.failure(RuntimeException())
        viewModel.onPasswordActualChange("Mpaz2026")
        viewModel.onPasswordNuevaChange("nueva1234")
        viewModel.onConfirmacionChange("nueva1234")

        viewModel.cambiarPassword()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("No se pudo completar la operación.", viewModel.estado.value.error)
    }

    @Test
    fun ignoraOtraOperacionMientrasEspera() {
        val viewModel = crear()
        coEvery { repository.actualizarPerfil(any(), any(), any(), any()) } returns Result.success(estudiante)
        viewModel.guardarPerfil()
        viewModel.guardarPerfil()
        viewModel.onPasswordActualChange("Mpaz2026")
        viewModel.onPasswordNuevaChange("nueva1234")
        viewModel.onConfirmacionChange("nueva1234")
        viewModel.cambiarPassword()
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.actualizarPerfil(any(), any(), any(), any()) }
        coVerify(exactly = 0) { repository.cambiarPassword(any(), any(), any()) }
    }

    @Test
    fun escribirLimpiaMensajesYErrores() {
        val viewModel = crear()
        viewModel.onNombreChange("")
        viewModel.guardarPerfil()
        assertTrue(viewModel.estado.value.errorNombre != null)

        viewModel.onNombreChange("Sofía")

        assertNull(viewModel.estado.value.errorNombre)
        assertNull(viewModel.estado.value.mensaje)
    }
}
