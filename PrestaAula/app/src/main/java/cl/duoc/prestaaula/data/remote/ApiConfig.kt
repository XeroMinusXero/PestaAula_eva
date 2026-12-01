package cl.duoc.prestaaula.data.remote

/**
 * Direcciones de los servicios que consume la app.
 *
 * - Emulador de Android Studio: 10.0.2.2 es el "localhost" del computador.
 * - Celular físico: reemplaza HOST por la IP del computador en la misma red Wi-Fi
 *   (en Windows se ve con el comando `ipconfig`, por ejemplo 192.168.1.15).
 */
object ApiConfig {
    const val HOST = "localhost"

    /** Microservicio propio de inventario (Spring Boot, puerto 8081). */
    const val URL_EQUIPOS = "http://$HOST:8081/"

    /** Microservicio propio de reservas (Spring Boot, puerto 8082). */
    const val URL_RESERVAS = "http://$HOST:8082/"

    /** API externa pública de feriados (Nager.Date). No requiere clave. */
    const val URL_FERIADOS = "https://date.nager.at/"

    /** API de práctica del profesor (EduForal), solo lectura. */
    const val URL_EDUFORAL = "https://eduforal.com/api/practica/v1/"
}
