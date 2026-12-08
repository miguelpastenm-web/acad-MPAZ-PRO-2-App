package cl.duoc.mpazpro.domain.usuario

import cl.duoc.mpazpro.ui.navigation.AppScreens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsuarioTest {

    private fun crear(rol: Rol) = Usuario.crear(rol, 7, "Ana", "Rojas", "ana@mpaz.cl")

    @Test
    fun laFabricaCreaLaSubclaseDeCadaRol() {
        assertTrue(crear(Rol.UTP) is UsuarioUtp)
        assertTrue(crear(Rol.DOCENTE) is UsuarioDocente)
        assertTrue(crear(Rol.ESTUDIANTE) is UsuarioEstudiante)
        assertTrue(crear(Rol.APODERADO) is UsuarioApoderado)
        Rol.entries.forEach { assertEquals(it, crear(it).rol) }
    }

    @Test
    fun laUtpGestionaContenidosUsuariosYVinculos() {
        assertEquals(
            setOf(
                Permiso.EDITAR_PERFIL,
                Permiso.GESTIONAR_CONTENIDOS,
                Permiso.GESTIONAR_USUARIOS,
                Permiso.VALIDAR_VINCULOS
            ),
            crear(Rol.UTP).permisos()
        )
    }

    @Test
    fun elDocenteAsignaObjetivosYVeInformes() {
        assertEquals(
            setOf(Permiso.EDITAR_PERFIL, Permiso.ASIGNAR_OA, Permiso.VER_INFORMES),
            crear(Rol.DOCENTE).permisos()
        )
    }

    @Test
    fun elEstudianteResuelveYVeSoloSuProgreso() {
        val estudiante = crear(Rol.ESTUDIANTE)
        assertEquals(
            setOf(Permiso.EDITAR_PERFIL, Permiso.RESOLVER_EVALUACION, Permiso.VER_PROGRESO_PROPIO),
            estudiante.permisos()
        )
        assertFalse(estudiante.tienePermiso(Permiso.VER_PROGRESO_VINCULADOS))
    }

    @Test
    fun elApoderadoSoloVeElProgresoDeSusVinculados() {
        val apoderado = crear(Rol.APODERADO)
        assertEquals(setOf(Permiso.EDITAR_PERFIL, Permiso.VER_PROGRESO_VINCULADOS), apoderado.permisos())
        assertTrue(apoderado.tienePermiso(Permiso.VER_PROGRESO_VINCULADOS))
        assertFalse(apoderado.tienePermiso(Permiso.RESOLVER_EVALUACION))
    }

    @Test
    fun todosLosRolesPuedenEditarSuPerfil() {
        Rol.entries.forEach { assertTrue(crear(it).tienePermiso(Permiso.EDITAR_PERFIL)) }
    }

    @Test
    fun cadaRolTieneSuPantallaDeInicio() {
        assertEquals(AppScreens.InicioUtp.route, crear(Rol.UTP).rutaInicio())
        assertEquals(AppScreens.InicioDocente.route, crear(Rol.DOCENTE).rutaInicio())
        assertEquals(AppScreens.HomeEstudiante.route, crear(Rol.ESTUDIANTE).rutaInicio())
        assertEquals(AppScreens.InicioApoderado.route, crear(Rol.APODERADO).rutaInicio())
    }

    @Test
    fun conPerfilConservaElRolYElIdentificador() {
        val original = crear(Rol.DOCENTE)
        val editado = original.conPerfil("Ana María", "Rojas", "ana.maria@mpaz.cl")

        assertTrue(editado is UsuarioDocente)
        assertEquals(7, editado.id)
        assertEquals("Ana María Rojas", editado.nombreCompleto)
        assertEquals("ana.maria@mpaz.cl", editado.correo)
        assertNotEquals(original, editado)
    }

    @Test
    fun dosUsuariosSonIgualesSiCoincidenRolYDatos() {
        assertEquals(crear(Rol.UTP), crear(Rol.UTP))
        assertEquals(crear(Rol.UTP).hashCode(), crear(Rol.UTP).hashCode())
        assertNotEquals(crear(Rol.UTP), crear(Rol.DOCENTE))
        assertNotEquals(crear(Rol.UTP), "ana@mpaz.cl")
        assertEquals("UTP(7, ana@mpaz.cl)", crear(Rol.UTP).toString())
    }

    @Test
    fun elRolSeLeeDelTextoDelServidor() {
        assertEquals(Rol.APODERADO, Rol.desde("APODERADO"))
        assertEquals(Rol.DOCENTE, Rol.desde(" docente "))
        assertNull(Rol.desde("DIRECTOR"))
        assertNull(Rol.desde(null))
        assertEquals("Jefatura UTP", Rol.UTP.etiqueta)
    }

    @Test
    fun lasExcepcionesTraenUnMensajeParaLaPantalla() {
        assertEquals("Correo o contraseña incorrectos.", AuthException.CredencialesInvalidas().message)
        assertEquals("Tu cuenta está pendiente de validación por la UTP.", AuthException.CuentaPendiente().message)
        assertEquals("Ese correo ya está registrado.", AuthException.CorreoYaRegistrado().message)
        assertEquals("El código no es válido o ya venció.", AuthException.CodigoInvalido().message)
        assertTrue(AuthException.SinConexion().message!!.contains("ms-usuarios"))
        assertEquals("Otro motivo", AuthException.Rechazada("Otro motivo").message)
    }
}
