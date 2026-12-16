package cl.duoc.prestaaula.data.remote

/**
 * Direcciones de los servicios que consume la app.
 *
 * HOST de los microservicios (corren en el PC con VS Code + MySQL de XAMPP):
 * - "localhost"  -> teléfono por cable USB con "adb reverse" (recomendado en la U: el Wi-Fi aísla equipos).
 * - "10.0.2.2"   -> emulador de Android Studio.
 * - "192.168.x.x" -> teléfono y PC en la misma red Wi-Fi (IP del PC, ver con ipconfig).
 */
object ApiConfig {
    const val HOST = "localhost"

    /** ms-equipos: inventario + catálogo del profesor (consume la API EduForal). */
    const val URL_EQUIPOS = "http://$HOST:8081/"

    /** ms-prestamos: reservas, entregas y devoluciones (valida feriados en el servidor). */
    const val URL_PRESTAMOS = "http://$HOST:8082/"

    /** ms-usuarios: inicio de sesión y horario docente. */
    const val URL_USUARIOS = "http://$HOST:8083/"

    /** API externa pública de feriados de Chile (Nager.Date), para la pantalla Feriados. */
    const val URL_FERIADOS = "https://date.nager.at/"
}
