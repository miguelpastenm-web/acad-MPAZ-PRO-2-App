package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.remote.dto.CambioPasswordRequest
import cl.duoc.mpazpro.data.remote.dto.LoginRequest
import cl.duoc.mpazpro.data.remote.dto.PerfilRequest
import cl.duoc.mpazpro.data.remote.dto.RecuperarDto
import cl.duoc.mpazpro.data.remote.dto.RecuperarRequest
import cl.duoc.mpazpro.data.remote.dto.RegistroRequest
import cl.duoc.mpazpro.data.remote.dto.RestablecerRequest
import cl.duoc.mpazpro.data.remote.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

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
}
