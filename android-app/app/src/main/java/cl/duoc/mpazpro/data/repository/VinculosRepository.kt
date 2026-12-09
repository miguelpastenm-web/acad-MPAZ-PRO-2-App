package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.RetrofitClient
import cl.duoc.mpazpro.data.remote.UsuariosApi
import cl.duoc.mpazpro.data.remote.dto.VinculoDto
import cl.duoc.mpazpro.data.remote.dto.VinculoRequest
import cl.duoc.mpazpro.domain.usuario.EstadoVinculo
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.domain.usuario.Vinculo

/**
 * Vínculos apoderado-estudiante de ms-usuarios: lo que ve el apoderado y la bandeja de la UTP.
 * Los ViewModels dependen de esta interfaz, así las pruebas pueden reemplazar el servidor.
 */
interface VinculosRepository {
    /** Estudiantes con vínculo aprobado del apoderado. */
    suspend fun estudiantesVinculados(apoderadoId: Int): Result<List<Usuario>>
    suspend fun solicitudesDeApoderado(apoderadoId: Int): Result<List<Vinculo>>
    suspend fun solicitarVinculo(apoderadoId: Int, correoEstudiante: String): Result<Vinculo>
    suspend fun pendientes(): Result<List<Vinculo>>
    suspend fun aprobar(vinculoId: Int): Result<Vinculo>
    suspend fun rechazar(vinculoId: Int): Result<Vinculo>
}

class VinculosRemoteRepository(
    private val api: UsuariosApi = RetrofitClient.usuarios.create(UsuariosApi::class.java)
) : VinculosRepository {

    override suspend fun estudiantesVinculados(apoderadoId: Int): Result<List<Usuario>> =
        LlamadasUsuarios.conCuerpo({ api.estudiantesVinculados(apoderadoId) }) { lista -> lista.map { it.aDominio() } }

    override suspend fun solicitudesDeApoderado(apoderadoId: Int): Result<List<Vinculo>> =
        LlamadasUsuarios.conCuerpo({ api.vinculosDeApoderado(apoderadoId) }) { lista -> lista.map { it.aDominio() } }

    override suspend fun solicitarVinculo(apoderadoId: Int, correoEstudiante: String): Result<Vinculo> =
        LlamadasUsuarios.conCuerpo({
            api.solicitarVinculo(apoderadoId, VinculoRequest(correoEstudiante.trim().lowercase()))
        }) { it.aDominio() }

    override suspend fun pendientes(): Result<List<Vinculo>> =
        LlamadasUsuarios.conCuerpo({ api.vinculos(EstadoVinculo.PENDIENTE.name) }) { lista ->
            lista.map { it.aDominio() }.sortedBy { it.fechaSolicitud ?: Long.MAX_VALUE }
        }

    override suspend fun aprobar(vinculoId: Int): Result<Vinculo> =
        LlamadasUsuarios.conCuerpo({ api.aprobarVinculo(vinculoId) }) { it.aDominio() }

    override suspend fun rechazar(vinculoId: Int): Result<Vinculo> =
        LlamadasUsuarios.conCuerpo({ api.rechazarVinculo(vinculoId) }) { it.aDominio() }

    private fun VinculoDto.aDominio() = Vinculo(
        id = id,
        apoderadoId = apoderadoId,
        apoderadoNombre = apoderadoNombre.orEmpty(),
        estudianteId = estudianteId,
        estudianteNombre = estudianteNombre.orEmpty(),
        estudianteCorreo = estudianteCorreo.orEmpty(),
        estado = EstadoVinculo.desde(estado),
        fechaSolicitud = fechaSolicitud
    )
}
