package cl.duoc.prestaaula.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints del microservicio ms-reservas. */
interface ReservasApi {

    @GET("api/reservas")
    suspend fun listarPorDocente(@Query("docenteCorreo") correo: String): List<ReservaDto>

    @POST("api/reservas")
    suspend fun crear(@Body datos: ReservaRequestDto): ReservaDto

    @PATCH("api/reservas/{id}/cancelar")
    suspend fun cancelar(@Path("id") id: Long): ReservaDto
}
