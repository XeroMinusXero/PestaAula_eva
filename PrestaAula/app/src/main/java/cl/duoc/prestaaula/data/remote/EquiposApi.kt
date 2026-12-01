package cl.duoc.prestaaula.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Endpoints del microservicio ms-equipos. Retrofit genera la implementación. */
interface EquiposApi {

    @GET("api/equipos")
    suspend fun listar(): List<EquipoDto>

    @POST("api/equipos")
    suspend fun crear(@Body datos: EquipoRequestDto): EquipoDto

    @PUT("api/equipos/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body datos: EquipoRequestDto): EquipoDto

    @PATCH("api/equipos/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Long, @Body datos: CambioEstadoDto): EquipoDto

    /** El servidor responde 204 (sin cuerpo); por eso se usa Response<Unit>. */
    @DELETE("api/equipos/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
