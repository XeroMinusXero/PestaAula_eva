package cl.duoc.prestaaula.model

import java.time.LocalTime

data class BloqueHorario(
    val numero: Int,
    val inicio: LocalTime,
    val fin: LocalTime
)

object BloquesHorarios {
    val todos = listOf(
        BloqueHorario(1, LocalTime.of(8, 0), LocalTime.of(8, 45)),
        BloqueHorario(2, LocalTime.of(8, 45), LocalTime.of(9, 30)),
        BloqueHorario(3, LocalTime.of(9, 45), LocalTime.of(10, 30)),
        BloqueHorario(4, LocalTime.of(10, 30), LocalTime.of(11, 15)),
        BloqueHorario(5, LocalTime.of(11, 30), LocalTime.of(12, 15)),
        BloqueHorario(6, LocalTime.of(12, 15), LocalTime.of(13, 0)),
        BloqueHorario(7, LocalTime.of(14, 0), LocalTime.of(14, 45)),
        BloqueHorario(8, LocalTime.of(14, 45), LocalTime.of(15, 30)),
        BloqueHorario(9, LocalTime.of(15, 10), LocalTime.of(16, 40))
    )
}
