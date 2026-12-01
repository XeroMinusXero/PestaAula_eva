package cl.duoc.prestaaula.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

/** API externa Nager.Date: GET https://date.nager.at/api/v3/PublicHolidays/2026/CL */
interface FeriadosApi {

    @GET("api/v3/PublicHolidays/{anio}/CL")
    suspend fun feriadosDeChile(@Path("anio") anio: Int): List<FeriadoDto>
}
