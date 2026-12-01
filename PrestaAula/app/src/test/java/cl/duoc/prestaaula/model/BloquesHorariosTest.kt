package cl.duoc.prestaaula.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Reglas de negocio de los bloques horarios escolares.
 * Herramienta: Kotest (estilo StringSpec), pensado para lógica de negocio.
 * Cada prueba se escribe como una frase que describe la regla.
 */
class BloquesHorariosTest : StringSpec({

    val bloques = BloquesHorarios.todos
    val dia = LocalDate.of(2026, 11, 5)

    "la jornada tiene 9 bloques numerados del 1 al 9" {
        bloques shouldHaveSize 9
        bloques.map { it.numero } shouldBe (1..9).toList()
    }

    "el primer bloque comienza a las 08:00 y dura 45 minutos" {
        bloques.first().inicio shouldBe LocalTime.of(8, 0)
        bloques.first().fin shouldBe LocalTime.of(8, 45)
    }

    "cada bloque termina después de comenzar" {
        bloques.forEach { bloque ->
            bloque.inicio.isBefore(bloque.fin) shouldBe true
        }
    }

    "los bloques están ordenados por hora de inicio" {
        bloques.zipWithNext().forEach { (anterior, siguiente) ->
            anterior.inicio.isBefore(siguiente.inicio) shouldBe true
        }
    }

    "los bloques 1 y 2 son consecutivos y no se superponen" {
        val b1 = bloques[0]
        val b2 = bloques[1]
        b1.fin shouldBe b2.inicio
        ReglasReserva.seSolapan(
            LocalDateTime.of(dia, b1.inicio), LocalDateTime.of(dia, b1.fin),
            LocalDateTime.of(dia, b2.inicio), LocalDateTime.of(dia, b2.fin)
        ) shouldBe false
    }

    "el recreo entre los bloques 2 y 3 dura 15 minutos" {
        bloques[1].fin shouldBe LocalTime.of(9, 30)
        bloques[2].inicio shouldBe LocalTime.of(9, 45)
    }

    "reservar desde el bloque 1 hasta el 2 choca con una reserva del bloque 2" {
        val reservaBloque2 = Prestamo(
            equipoId = 1, docenteId = 2, curso = "5°A",
            inicio = LocalDateTime.of(dia, bloques[1].inicio),
            fin = LocalDateTime.of(dia, bloques[1].fin)
        )
        ReglasReserva.hayChoque(
            LocalDateTime.of(dia, bloques[0].inicio),
            LocalDateTime.of(dia, bloques[1].fin),
            listOf(reservaBloque2)
        ) shouldBe true
    }
})
