package cl.duoc.prestaaula.model

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatos {
    val ISO_MIN: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    val FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val FECHA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    private val ES_CL: Locale = Locale.forLanguageTag("es-CL")

    /** "lunes 14 de diciembre de 2026": más fácil de leer que 14/12/2026. */
    val FECHA_LARGA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES_CL)

    /** "14 dic": para listas compactas. */
    val DIA_MES: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", ES_CL)

    /** "diciembre": nombre del mes. */
    val MES: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM", ES_CL)

    /** "lun": día de la semana abreviado. */
    val DIA_CORTO: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", ES_CL)
}

fun LocalDateTime.aBd(): String = format(Formatos.ISO_MIN)

fun String.desdeBd(): LocalDateTime = LocalDateTime.parse(this, Formatos.ISO_MIN)

/** Formato que entienden los microservicios (Jackson): "2026-12-14T08:00:00". */
fun LocalDateTime.aServidor(): String = withSecond(0).withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

/** El servidor puede enviar segundos y fracciones; la app trabaja a nivel de minuto. */
fun String.desdeServidor(): LocalDateTime = LocalDateTime.parse(this).withSecond(0).withNano(0)
