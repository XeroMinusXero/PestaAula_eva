package cl.duoc.prestaaula

import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Prestamo
import cl.duoc.prestaaula.model.ReglasReserva
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ReglasReservaTest {
    private val base = LocalDateTime.of(2026, 11, 5, 9, 0)
    private fun prestamo(estado: EstadoPrestamo) = Prestamo(
        equipoId = 1, docenteId = 2, curso = "5°A",
        inicio = base, fin = base.plusMinutes(45), estado = estado
    )

    @Test fun dosHorariosConFinEInicioIgualNoChocan() {
        assertFalse(ReglasReserva.seSolapan(base, base.plusMinutes(45),
            base.plusMinutes(45), base.plusMinutes(90)))
    }

    @Test fun reservaSolapadaEsRechazada() {
        assertTrue(ReglasReserva.hayChoque(base.plusMinutes(20), base.plusMinutes(60),
            listOf(prestamo(EstadoPrestamo.RESERVADO))))
    }

    @Test fun prestamoRetiradoMantieneBloqueadoElRango() {
        assertTrue(ReglasReserva.hayChoque(base, base.plusMinutes(40),
            listOf(prestamo(EstadoPrestamo.RETIRADO))))
    }

    @Test fun reservasCanceladasYDevueltasNoBloquean() {
        assertFalse(ReglasReserva.hayChoque(base, base.plusMinutes(40),
            listOf(prestamo(EstadoPrestamo.CANCELADO), prestamo(EstadoPrestamo.DEVUELTO))))
    }
}
