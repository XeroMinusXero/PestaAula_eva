package cl.duoc.prestaaula.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/*
 * API de práctica del profesor (EduForal), Ruta C del taller "Conecta tu proyecto".
 * Solo lectura: datos ficticios, sin reservas reales. Por eso NO se guarda en Room
 * ni se mezcla con EquipoEntity: es un catálogo de consulta separado.
 *
 * GET https://eduforal.com/api/practica/v1/equipos
 * GET https://eduforal.com/api/practica/v1/equipos/1
 * GET https://eduforal.com/api/practica/v1/equipos?disponible=true&q=notebook
 */

/** Contrato del servidor: {"id":1,"nombre":"Notebook de aula","disponible":true,"ubicacion":null} */
data class EquipoPracticaDto(
    val id: Int,
    val nombre: String,
    val disponible: Boolean,
    val ubicacion: String? // puede llegar null
)

/** La lista llega envuelta: {"equipos": [ ... ]} */
data class CatalogoEquiposPracticaDto(val equipos: List<EquipoPracticaDto>)

interface EduForalApi {

    @GET("equipos")
    suspend fun listarEquipos(
        @Query("q") busqueda: String? = null,          // si es null, Retrofit no lo agrega a la URL
        @Query("disponible") disponible: Boolean? = null
    ): CatalogoEquiposPracticaDto

    @GET("equipos/{id}")
    suspend fun obtenerEquipo(@Path("id") id: Int): EquipoPracticaDto
}
