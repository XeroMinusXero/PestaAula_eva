package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.PrestamosApi
import cl.duoc.prestaaula.data.room.PrestamoDao
import io.mockk.Called
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Validaciones de formulario que PrestamoRepository.crearReserva hace ANTES de llamar
 * al microservicio. Si alguna falla, no debe salir ninguna petición: `api wasNot Called`.
 * Las reglas de negocio (horario docente, choques, feriados) las valida ms-prestamos
 * y se prueban en PrestamoServiceTest (Spring).
 */
class PrestamoRepositoryValidacionesTest {

    private val api = mockk<PrestamosApi>()
    private val dao = mockk<PrestamoDao>()
    private val repo = PrestamoRepository(api, dao, mockk())

    private val manana = LocalDate.now().plusDays(1)
    private val inicio = LocalDateTime.of(manana, LocalTime.of(8, 0))
    private val fin = LocalDateTime.of(manana, LocalTime.of(8, 45))

    @Test fun cursoVacioEsRechazado() = runTest {
        val error = runCatching { repo.crearReserva(1, 2, "   ", inicio, fin) }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals("Debes indicar el curso", error?.message)
        verify { api wasNot Called }
    }

    @Test fun reservaEnElPasadoEsRechazada() = runTest {
        val ayer = LocalDate.now().minusDays(1)
        val error = runCatching {
            repo.crearReserva(1, 2, "5°A",
                LocalDateTime.of(ayer, LocalTime.of(8, 0)),
                LocalDateTime.of(ayer, LocalTime.of(8, 45)))
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals("La reserva debe empezar en el futuro", error?.message)
        verify { api wasNot Called }
    }

    @Test fun reservaQueAbarcaDosDiasEsRechazada() = runTest {
        val finOtroDia = LocalDateTime.of(manana.plusDays(1), LocalTime.of(8, 45))
        val error = runCatching { repo.crearReserva(1, 2, "5°A", inicio, finOtroDia) }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals("La reserva debe estar en un mismo día", error?.message)
        verify { api wasNot Called }
    }
}
