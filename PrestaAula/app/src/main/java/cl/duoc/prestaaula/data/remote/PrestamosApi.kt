package cl.duoc.prestaaula.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** ms-prestamos (puerto 8082). Todas las reglas de negocio se validan en el servidor. */
interface PrestamosApi {

    @GET("api/prestamos")
    suspend fun listar(
        @Query("docenteId") docenteId: Long? = null,
        @Query("equipoId") equipoId: Long? = null,
        @Query("activos") activos: Boolean? = null
    ): List<PrestamoDto>

    @GET("api/prestamos/{id}")
    suspend fun obtener(@Path("id") id: Long): PrestamoDto

    @GET("api/prestamos/{id}/foto")
    suspend fun foto(@Path("id") id: Long): FotoDto

    @POST("api/prestamos")
    suspend fun reservar(@Body datos: ReservaBody): PrestamoDto

    @POST("api/prestamos/{id}/cancelar")
    suspend fun cancelar(@Path("id") id: Long, @Body datos: AccionDocenteBody): PrestamoDto

    @POST("api/prestamos/{id}/entregar")
    suspend fun entregar(@Path("id") id: Long): PrestamoDto

    @POST("api/prestamos/{id}/confirmar-retiro")
    suspend fun confirmarRetiro(@Path("id") id: Long, @Body datos: AccionDocenteBody): PrestamoDto

    @POST("api/prestamos/{id}/confirmar-devolucion")
    suspend fun confirmarDevolucion(@Path("id") id: Long, @Body datos: AccionDocenteBody): PrestamoDto

    @POST("api/prestamos/{id}/devolver")
    suspend fun devolver(@Path("id") id: Long, @Body datos: DevolucionBody): PrestamoDto

    /** Equipo en mantención o eliminado: se cancelan sus reservas pendientes. */
    @POST("api/prestamos/equipo/{equipoId}/cancelar-reservas")
    suspend fun cancelarReservasDeEquipo(@Path("equipoId") equipoId: Long): CanceladasDto
}
