package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.mensajeHttp
import com.squareup.moshi.JsonDataException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException
import java.io.IOException

/**
 * ¿La app está conectada a los microservicios? Todas las pantallas lo observan para
 * mostrar el aviso "Sin conexión: estás viendo los datos guardados".
 */
object Conectividad {
    private val _enLinea = MutableStateFlow(true)
    val enLinea: StateFlow<Boolean> = _enLinea.asStateFlow()

    fun marcarEnLinea() { _enLinea.value = true }
    fun marcarSinConexion() { _enLinea.value = false }
}

/** Se intentó guardar un cambio sin conexión con el servidor. */
class SinConexionException(accion: String) : IllegalStateException(
    "Sin conexión con el servidor del colegio. Para $accion necesitas conexión. " +
        "Mientras tanto puedes revisar los datos guardados."
)

private const val SERVIDOR = "del colegio"

/**
 * LECTURA "como Facebook":
 * 1) intenta descargar datos frescos del microservicio y guardarlos en Room;
 * 2) si no hay conexión (o el servidor está caído), no falla: marca "sin conexión";
 * 3) siempre responde leyendo Room, así la pantalla muestra lo último guardado.
 */
internal suspend fun <T> leerConCache(refrescar: suspend () -> Unit, leerLocal: suspend () -> T): T {
    try {
        refrescar()
        Conectividad.marcarEnLinea()
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        Conectividad.marcarSinConexion()
    } catch (e: HttpException) {
        if (e.code() >= 500) Conectividad.marcarSinConexion()
        else throw IllegalStateException(mensajeHttp(e, SERVIDOR))
    } catch (e: JsonDataException) {
        throw IllegalStateException("La respuesta del servidor no tiene el formato que espera la app")
    }
    return leerLocal()
}

/**
 * ESCRITURA: siempre va al microservicio (él valida las reglas y guarda en MySQL).
 * Si responde con error se muestra su mensaje; sin conexión no se guarda nada.
 */
internal suspend fun <T> enServidor(accion: String, llamada: suspend () -> T): T {
    try {
        return llamada().also { Conectividad.marcarEnLinea() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        throw IllegalStateException(mensajeHttp(e, SERVIDOR))
    } catch (e: JsonDataException) {
        throw IllegalStateException("La respuesta del servidor no tiene el formato que espera la app")
    } catch (e: IOException) {
        Conectividad.marcarSinConexion()
        throw SinConexionException(accion)
    }
}
