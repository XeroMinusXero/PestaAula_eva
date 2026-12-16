package cl.duoc.prestaaula.data.remote

import com.squareup.moshi.JsonDataException
import retrofit2.HttpException
import java.io.IOException

/**
 * Texto para un error HTTP: usa el "mensaje" que envía el microservicio
 * (ej: "El equipo ya está reservado o permanece prestado"); si no viene, uno genérico.
 */
fun mensajeHttp(e: HttpException, nombreServicio: String): String {
    val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
    val mensaje = runCatching {
        cuerpo?.let { RetrofitClient.moshi.adapter(ErrorDto::class.java).fromJson(it)?.mensaje }
    }.getOrNull()
    return if (!mensaje.isNullOrBlank()) mensaje
    else "El servicio $nombreServicio respondió con error ${e.code()}"
}

/**
 * Ejecuta una llamada a un servicio EXTERNO (API de feriados) y traduce sus errores
 * a mensajes entendibles sin cerrar la app.
 */
suspend fun <T> llamarServicio(nombreServicio: String, llamada: suspend () -> T): T {
    try {
        return llamada()
    } catch (e: HttpException) {
        throw IllegalStateException(mensajeHttp(e, nombreServicio))
    } catch (e: JsonDataException) {
        throw IllegalStateException("La respuesta de $nombreServicio no tiene el formato que espera la app")
    } catch (e: IOException) {
        throw IllegalStateException("No se pudo conectar con $nombreServicio. Revisa tu conexión a internet.")
    }
}
