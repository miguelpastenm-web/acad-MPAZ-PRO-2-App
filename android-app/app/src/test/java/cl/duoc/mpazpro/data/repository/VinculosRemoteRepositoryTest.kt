package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.UsuariosApi
import cl.duoc.mpazpro.data.remote.dto.UsuarioDto
import cl.duoc.mpazpro.data.remote.dto.VinculoDto
import cl.duoc.mpazpro.data.remote.dto.VinculoRequest
import cl.duoc.mpazpro.domain.usuario.AuthException
import cl.duoc.mpazpro.domain.usuario.EstadoVinculo
import cl.duoc.mpazpro.domain.usuario.UsuarioEstudiante
import cl.duoc.mpazpro.domain.usuario.Vinculo
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class VinculosRemoteRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val repository = VinculosRemoteRepository(api)

    private fun dto(id: Int, estado: String?, fecha: Long?) =
        VinculoDto(id, 4, "Luis Paz", 1, "Sofía Muñoz", "estudiante@mpaz.cl", estado, fecha)

    private fun <T> error(codigo: Int, json: String): Response<T> =
        Response.error(codigo, ResponseBody.create(MediaType.get("application/json"), json))

    @Test
    fun convierteLosEstudiantesVinculadosEnUsuarios() = runTest {
        coEvery { api.estudiantesVinculados(4) } returns
            Response.success(listOf(UsuarioDto(1, "Sofía", "Muñoz", "estudiante@mpaz.cl", "ESTUDIANTE")))

        val estudiantes = repository.estudiantesVinculados(4).getOrThrow()

        assertEquals(1, estudiantes.size)
        assertTrue(estudiantes[0] is UsuarioEstudiante)
        assertEquals("Sofía Muñoz", estudiantes[0].nombreCompleto)
    }

    @Test
    fun convierteLasSolicitudesConSuEstado() = runTest {
        coEvery { api.vinculosDeApoderado(4) } returns
            Response.success(listOf(dto(7, "RECHAZADO", 10L), VinculoDto(8, 4, null, 2, null, null, null, null)))

        val solicitudes = repository.solicitudesDeApoderado(4).getOrThrow()

        assertEquals(
            Vinculo(7, 4, "Luis Paz", 1, "Sofía Muñoz", "estudiante@mpaz.cl", EstadoVinculo.RECHAZADO, 10L),
            solicitudes[0]
        )
        assertEquals(Vinculo(8, 4, "", 2, "", "", EstadoVinculo.PENDIENTE, null), solicitudes[1])
    }

    @Test
    fun solicitaUnVinculoConElCorreoNormalizado() = runTest {
        coEvery { api.solicitarVinculo(4, VinculoRequest("tomas@mpaz.cl")) } returns
            Response.success(dto(9, "PENDIENTE", 20L))

        val vinculo = repository.solicitarVinculo(4, " Tomas@MPAZ.cl ").getOrThrow()

        assertEquals(EstadoVinculo.PENDIENTE, vinculo.estado)
        coVerify(exactly = 1) { api.solicitarVinculo(4, VinculoRequest("tomas@mpaz.cl")) }
    }

    @Test
    fun unVinculoRepetidoMuestraElMensajeDelServidor() = runTest {
        coEvery { api.solicitarVinculo(any(), any()) } returns
            error(409, """{"status":409,"mensaje":"Ya existe un vínculo entre ese apoderado y ese estudiante"}""")

        val error = repository.solicitarVinculo(4, "estudiante@mpaz.cl").exceptionOrNull()

        assertEquals("Ya existe un vínculo entre ese apoderado y ese estudiante", error?.message)
    }

    @Test
    fun laBandejaPideLosPendientesDelMasAntiguoAlMasNuevo() = runTest {
        coEvery { api.vinculos("PENDIENTE") } returns
            Response.success(listOf(dto(3, "PENDIENTE", 300L), dto(1, "PENDIENTE", null), dto(2, "PENDIENTE", 100L)))

        val pendientes = repository.pendientes().getOrThrow()

        assertEquals(listOf(2, 3, 1), pendientes.map { it.id })
    }

    @Test
    fun apruebaYRechaza() = runTest {
        coEvery { api.aprobarVinculo(5) } returns Response.success(dto(5, "APROBADO", 1L))
        coEvery { api.rechazarVinculo(6) } returns Response.success(dto(6, "RECHAZADO", 1L))

        assertEquals(EstadoVinculo.APROBADO, repository.aprobar(5).getOrThrow().estado)
        assertEquals(EstadoVinculo.RECHAZADO, repository.rechazar(6).getOrThrow().estado)
    }

    @Test
    fun resolverUnaSolicitudYaResueltaMuestraElMensaje() = runTest {
        coEvery { api.aprobarVinculo(5) } returns error(400, """{"status":400,"mensaje":"El vínculo ya fue aprobado"}""")

        val error = repository.aprobar(5).exceptionOrNull()

        assertTrue(error is AuthException.Rechazada)
        assertEquals("El vínculo ya fue aprobado", error?.message)
    }

    @Test
    fun sinServidorDevuelveSinConexion() = runTest {
        coEvery { api.vinculos(any()) } throws IOException("Connection refused")

        assertTrue(repository.pendientes().exceptionOrNull() is AuthException.SinConexion)
    }
}
