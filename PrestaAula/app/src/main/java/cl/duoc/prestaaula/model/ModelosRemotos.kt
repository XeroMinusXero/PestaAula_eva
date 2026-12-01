package cl.duoc.prestaaula.model

import java.time.LocalDate
import java.time.LocalDateTime

/** Reserva guardada en el microservicio ms-reservas (persistencia remota). */
data class ReservaRemota(
    val id: Long,
    val equipoId: Long,
    val docenteCorreo: String,
    val curso: String,
    val inicio: LocalDateTime,
    val fin: LocalDateTime,
    val cancelada: Boolean
)

/** Feriado nacional obtenido de la API externa. */
data class Feriado(val fecha: LocalDate, val nombre: String)
