package cl.duoc.prestaaula.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** ms-usuarios (puerto 8083). */
interface UsuariosApi {

    /** 200 con el usuario, o 401 si el correo o la clave no coinciden. */
    @POST("api/usuarios/login")
    suspend fun login(@Body datos: LoginBody): UsuarioDto

    @GET("api/usuarios/{id}/horario")
    suspend fun horario(@Path("id") docenteId: Long): List<BloqueDto>

    @PUT("api/usuarios/{id}/horario/{dia}")
    suspend fun guardarDia(
        @Path("id") docenteId: Long,
        @Path("dia") dia: Int,
        @Body datos: HorarioDiaBody
    ): List<BloqueDto>
}
