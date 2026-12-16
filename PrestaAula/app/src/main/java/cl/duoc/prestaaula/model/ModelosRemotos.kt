package cl.duoc.prestaaula.model

import java.time.LocalDate

/** Feriado nacional obtenido de la API externa (Nager.Date). */
data class Feriado(val fecha: LocalDate, val nombre: String)
