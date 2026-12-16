package cl.duoc.prestaaula.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** ms-equipos (puerto 8081): inventario del colegio y catálogo del profesor. */
interface EquiposApi {

    @GET("api/equipos")
    suspend fun listar(): List<EquipoDto>

    @GET("api/equipos/{id}")
    suspend fun obtener(@Path("id") id: Long): EquipoDto

    @POST("api/equipos")
    suspend fun crear(@Body datos: EquipoBody): EquipoDto

    @PUT("api/equipos/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body datos: EquipoBody): EquipoDto

    @PATCH("api/equipos/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Long, @Body datos: CambioEstadoBody): EquipoDto

    /** Responde 204 sin cuerpo; por eso se recibe la Response completa. */
    @DELETE("api/equipos/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>

    // ----- Catálogo: inventario completo con el contrato de la API del profesor -----
    // ms-equipos copia automáticamente los equipos de la API del profesor al inventario
    // y publica todo con su misma ruta y parámetros (practica/v1/equipos?q=&disponible=).

    @GET("api/practica/v1/equipos")
    suspend fun catalogo(
        @Query("q") busqueda: String? = null, // si es null, Retrofit no lo agrega a la URL
        @Query("disponible") disponible: Boolean? = null
    ): CatalogoDto

    @GET("api/practica/v1/equipos/{id}")
    suspend fun detalleCatalogo(@Path("id") id: Long): EquipoPracticaDto
}
