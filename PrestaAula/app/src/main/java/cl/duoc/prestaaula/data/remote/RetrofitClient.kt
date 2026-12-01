package cl.duoc.prestaaula.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/**
 * Crea un cliente Retrofit por cada servicio. "by lazy" significa que se crea
 * la primera vez que se usa y luego se reutiliza.
 * Moshi (visto en clases) convierte JSON <-> data class de Kotlin.
 */
object RetrofitClient {

    /** Un solo Moshi para toda la app. KotlinJsonAdapterFactory entiende data class y valores null. */
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun crear(urlBase: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase) // debe terminar en "/"
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    val equiposApi: EquiposApi by lazy { crear(ApiConfig.URL_EQUIPOS).create(EquiposApi::class.java) }
    val reservasApi: ReservasApi by lazy { crear(ApiConfig.URL_RESERVAS).create(ReservasApi::class.java) }
    val feriadosApi: FeriadosApi by lazy { crear(ApiConfig.URL_FERIADOS).create(FeriadosApi::class.java) }
    val eduForalApi: EduForalApi by lazy { crear(ApiConfig.URL_EDUFORAL).create(EduForalApi::class.java) }
}
