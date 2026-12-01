package cl.duoc.prestaaula.model

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object Formatos {
    val ISO_MIN: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    val FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val FECHA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
}

fun LocalDateTime.aBd(): String = format(Formatos.ISO_MIN)

fun String.desdeBd(): LocalDateTime = LocalDateTime.parse(this, Formatos.ISO_MIN)
