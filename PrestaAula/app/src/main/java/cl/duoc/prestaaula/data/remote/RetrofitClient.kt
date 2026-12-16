package cl.duoc.prestaaula.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea un cliente Retrofit por cada servicio. "by lazy": se crea la primera vez que se usa.
 * Moshi (visto en clases) convierte JSON <-> data class de Kotlin.
 */
object RetrofitClient {

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    /** Si el PC no responde en 5 s se considera "sin conexión" y la app muestra la copia local. */
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun crear(urlBase: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase) // debe terminar en "/"
            .client(http)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    val usuariosApi: UsuariosApi by lazy { crear(ApiConfig.URL_USUARIOS).create(UsuariosApi::class.java) }
    val equiposApi: EquiposApi by lazy { crear(ApiConfig.URL_EQUIPOS).create(EquiposApi::class.java) }
    val prestamosApi: PrestamosApi by lazy { crear(ApiConfig.URL_PRESTAMOS).create(PrestamosApi::class.java) }
    val feriadosApi: FeriadosApi by lazy { crear(ApiConfig.URL_FERIADOS).create(FeriadosApi::class.java) }
}
