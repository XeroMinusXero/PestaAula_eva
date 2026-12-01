package cl.duoc.prestaaula.model

import java.time.LocalDateTime

class ChoqueDeHorarioException(mensaje: String) : Exception(mensaje)

class EquipoNoDisponibleException(mensaje: String) : Exception(mensaje)

object ReglasReserva {

    private val ESTADOS_ACTIVOS = setOf(EstadoPrestamo.RESERVADO, EstadoPrestamo.RETIRADO)

    fun seSolapan(
        inicioA: LocalDateTime, finA: LocalDateTime,
        inicioB: LocalDateTime, finB: LocalDateTime
    ): Boolean = inicioA < finB && finA > inicioB

    fun hayChoque(
        inicio: LocalDateTime,
        fin: LocalDateTime,
        existentes: List<Prestamo>
    ): Boolean = existentes.any {
        it.estado in ESTADOS_ACTIVOS && seSolapan(inicio, fin, it.inicio, it.fin)
    }
}
