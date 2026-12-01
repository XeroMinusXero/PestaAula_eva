package cl.duoc.prestaaula.data.remote

import com.squareup.moshi.JsonDataException
import retrofit2.HttpException
import java.io.IOException

/**
 * Ejecuta una llamada a un microservicio propio y traduce sus errores a mensajes entendibles:
 * - HTTP 4xx/5xx: usa el "mensaje" que envía el microservicio ({"mensaje": "..."}).
 * - JSON con otro formato: lo informa sin cerrar la app.
 * - Sin conexión: avisa que el servicio no está encendido o no se alcanza.
 */
suspend fun <T> llamarServicio(nombreServicio: String, llamada: suspend () -> T): T {
    try {
        return llamada()
    } catch (e: HttpException) {
        val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val mensaje = runCatching {
            cuerpo?.let { RetrofitClient.moshi.adapter(ErrorDto::class.java).fromJson(it)?.mensaje }
        }.getOrNull()
        throw IllegalStateException(mensaje ?: "El servicio $nombreServicio respondió con error ${e.code()}")
    } catch (e: JsonDataException) {
        throw IllegalStateException("La respuesta de $nombreServicio no tiene el formato que espera la app")
    } catch (e: IOException) {
        throw IllegalStateException("No se pudo conectar con $nombreServicio. Revisa que esté encendido y la IP en ApiConfig.")
    }
}
