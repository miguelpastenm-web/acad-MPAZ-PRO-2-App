package cl.duoc.mpazpro.viewmodel.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionesCuentaTest {

    @Test
    fun correo() {
        assertNull(ValidacionesCuenta.correo(" apoderado@mpaz.cl "))
        assertEquals("Ingresa tu correo.", ValidacionesCuenta.correo(""))
        assertEquals("El correo no tiene un formato válido.", ValidacionesCuenta.correo("apoderado@mpaz"))
    }

    @Test
    fun correoEstudiante() {
        assertNull(ValidacionesCuenta.correoEstudiante("estudiante@mpaz.cl"))
        assertEquals("Ingresa el correo del estudiante.", ValidacionesCuenta.correoEstudiante(" "))
        assertEquals(
            "El correo del estudiante no tiene un formato válido.",
            ValidacionesCuenta.correoEstudiante("estudiante")
        )
    }

    @Test
    fun contrasenaNuevaExigeOchoCaracteresConLetraYNumero() {
        assertNull(ValidacionesCuenta.passwordNueva("Mpaz2026"))
        assertEquals("Ingresa una contraseña.", ValidacionesCuenta.passwordNueva(""))
        listOf("abcdefgh", "12345678", "abc123").forEach {
            assertEquals(
                "Debe tener al menos 8 caracteres, con una letra y un número.",
                ValidacionesCuenta.passwordNueva(it)
            )
        }
    }

    @Test
    fun contrasenaDeLogin() {
        assertNull(ValidacionesCuenta.passwordLogin("x"))
        assertEquals("Ingresa tu contraseña.", ValidacionesCuenta.passwordLogin(""))
    }

    @Test
    fun confirmacion() {
        assertNull(ValidacionesCuenta.confirmacion("clave1234", "clave1234"))
        assertEquals("Repite la contraseña.", ValidacionesCuenta.confirmacion("clave1234", ""))
        assertEquals("Las contraseñas no coinciden.", ValidacionesCuenta.confirmacion("clave1234", "clave12345"))
    }

    @Test
    fun nombre() {
        assertNull(ValidacionesCuenta.nombre("Luis", "nombre"))
        assertEquals("Ingresa tu apellido.", ValidacionesCuenta.nombre("", "apellido"))
        assertEquals("El nombre admite hasta 60 caracteres.", ValidacionesCuenta.nombre("a".repeat(61), "nombre"))
    }

    @Test
    fun codigo() {
        assertNull(ValidacionesCuenta.codigo("042913"))
        assertEquals("Ingresa el código.", ValidacionesCuenta.codigo(""))
        assertEquals("El código tiene 6 dígitos.", ValidacionesCuenta.codigo("4291a3"))
    }
}
