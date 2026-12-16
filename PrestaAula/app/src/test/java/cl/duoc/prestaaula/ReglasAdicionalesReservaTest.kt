package cl.duoc.prestaaula

import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Prestamo
import cl.duoc.prestaaula.model.ReglasReserva
import cl.duoc.prestaaula.repository.PrestamoRepository
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReglasAdicionalesReservaTest {
    @Test
    fun reservasDelMismoEquipoEnHorariosSeparadosNoGeneranConflicto() {
        val inicio = LocalDate.of(2030, 5, 6).atTime(8, 0)
        val reserva = Prestamo(equipoId = 1, docenteId = 1, curso = "5A",
            inicio = inicio, fin = inicio.plusMinutes(45))

        assertFalse(ReglasReserva.hayChoque(inicio.plusHours(2), inicio.plusHours(3), listOf(reserva)))
    }

    @Test
    fun reservaConFinIgualOAnteriorAlInicioEsRechazada() = runTest {
        val repo = PrestamoRepository(mockk(), mockk(), mockk())
        val inicio = LocalDate.now().plusDays(2).atTime(8, 0)

        for (fin in listOf(inicio, inicio.minusMinutes(1))) {
            val error = runCatching { repo.crearReserva(1, 1, "5A", inicio, fin) }.exceptionOrNull()
            assertInstanceOf(IllegalArgumentException::class.java, error)
            assertEquals("El horario es inválido", error?.message)
        }
    }

    // ---------- Casos adicionales de choque de horario (fusión) ----------
    // Reserva existente de referencia: 09:00 a 09:45.
    private val base = LocalDate.of(2030, 5, 6).atTime(9, 0)

    private fun reserva(
        estado: EstadoPrestamo = EstadoPrestamo.RESERVADO,
        inicio: LocalDateTime = base,
        fin: LocalDateTime = base.plusMinutes(45)
    ) = Prestamo(equipoId = 1, docenteId = 2, curso = "5A", inicio = inicio, fin = fin, estado = estado)

    @Test
    fun reservasSuperpuestasGeneranConflicto() {
        // 09:30-10:15 se cruza con 09:00-09:45 entre las 09:30 y las 09:45.
        assertTrue(ReglasReserva.seSolapan(base.plusMinutes(30), base.plusMinutes(75), base, base.plusMinutes(45)))
    }

    @Test
    fun reservaIdenticaGeneraConflicto() {
        assertTrue(ReglasReserva.hayChoque(base, base.plusMinutes(45), listOf(reserva())))
    }

    @Test
    fun reservaQueContieneAOtraGeneraConflicto() {
        assertTrue(ReglasReserva.hayChoque(base.minusHours(1), base.plusHours(2), listOf(reserva())))
    }

    @Test
    fun reservaQueComienzaCuandoTerminaOtraNoGeneraConflicto() {
        assertFalse(ReglasReserva.hayChoque(base.plusMinutes(45), base.plusMinutes(90), listOf(reserva())))
    }

    @Test
    fun reservaQueTerminaCuandoComienzaOtraNoGeneraConflicto() {
        assertFalse(ReglasReserva.hayChoque(base.minusMinutes(45), base, listOf(reserva())))
    }

    @Test
    fun sinReservasExistentesNoHayConflicto() {
        assertFalse(ReglasReserva.hayChoque(base, base.plusMinutes(45), emptyList()))
    }

    @Test
    fun soloLasReservasActivasQueSeCruzanGeneranConflicto() {
        val existentes = listOf(
            reserva(EstadoPrestamo.CANCELADO),
            reserva(inicio = base.plusMinutes(30), fin = base.plusMinutes(75))
        )
        assertTrue(ReglasReserva.hayChoque(base, base.plusMinutes(45), existentes))
    }
}
