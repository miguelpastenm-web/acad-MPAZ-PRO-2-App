package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.CambioPasswordRequest
import cl.duoc.mpazpro.data.remote.dto.LoginRequest
import cl.duoc.mpazpro.data.remote.dto.PerfilRequest
import cl.duoc.mpazpro.data.remote.dto.RecuperarDto
import cl.duoc.mpazpro.data.remote.dto.RecuperarRequest
import cl.duoc.mpazpro.data.remote.dto.RegistroRequest
import cl.duoc.mpazpro.data.remote.dto.RestablecerRequest
import cl.duoc.mpazpro.data.remote.dto.UsuarioDto
import cl.duoc.mpazpro.data.remote.dto.VinculoDto
import cl.duoc.mpazpro.data.remote.dto.VinculoRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints de ms-usuarios (http://10.0.2.2:9083/) que usa la app. */
interface UsuariosApi {

    @POST("api/auth/login")
    suspend fun login(@Body solicitud: LoginRequest): Response<UsuarioDto>

    @POST("api/auth/registro")
    suspend fun registro(@Body solicitud: RegistroRequest): Response<UsuarioDto>

    @POST("api/auth/recuperar")
    suspend fun recuperar(@Body solicitud: RecuperarRequest): Response<RecuperarDto>

    @POST("api/auth/restablecer")
    suspend fun restablecer(@Body solicitud: RestablecerRequest): Response<Unit>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarPerfil(@Path("id") id: Int, @Body solicitud: PerfilRequest): Response<UsuarioDto>

    @PUT("api/usuarios/{id}/password")
    suspend fun cambiarPassword(@Path("id") id: Int, @Body solicitud: CambioPasswordRequest): Response<Unit>

    /** Estudiantes con vínculo aprobado: los únicos cuyo progreso ve el apoderado. */
    @GET("api/usuarios/{apoderadoId}/estudiantes")
    suspend fun estudiantesVinculados(@Path("apoderadoId") apoderadoId: Int): Response<List<UsuarioDto>>

    /** Solicitudes del apoderado con su estado. */
    @GET("api/usuarios/{apoderadoId}/vinculos")
    suspend fun vinculosDeApoderado(@Path("apoderadoId") apoderadoId: Int): Response<List<VinculoDto>>

    @POST("api/usuarios/{apoderadoId}/vinculos")
    suspend fun solicitarVinculo(
        @Path("apoderadoId") apoderadoId: Int,
        @Body solicitud: VinculoRequest
    ): Response<VinculoDto>

    /** Bandeja de la UTP, filtrada por estado. */
    @GET("api/vinculos")
    suspend fun vinculos(@Query("estado") estado: String?): Response<List<VinculoDto>>

    @PUT("api/vinculos/{id}/aprobar")
    suspend fun aprobarVinculo(@Path("id") id: Int): Response<VinculoDto>

    @PUT("api/vinculos/{id}/rechazar")
    suspend fun rechazarVinculo(@Path("id") id: Int): Response<VinculoDto>
}
