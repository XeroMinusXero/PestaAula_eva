package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import io.mockk.mockk
import io.mockk.verify
import io.mockk.Called
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Validaciones que PrestamoRepository.crearReserva hace ANTES de tocar la base de datos.
 *
 * La base de datos se simula con MockK. Si alguna validación falla, el repositorio
 * no debe usar la base: lo comprobamos con `verify { db wasNot Called }`.
 * Las reglas que sí consultan Room se prueban en androidTest (PrestamoRepositoryInstrumentadoTest).
 *
 * Los intervalos inválidos (fin <= inicio) ya se prueban en ReglasAdicionalesReservaTest.
 * Herramientas: JUnit 5, MockK y kotlinx-coroutines-test (runTest, porque crearReserva es suspend).
 */
class PrestamoRepositoryValidacionesTest {

    private val db = mockk<PrestaAulaDatabase>()
    private val repo = PrestamoRepository(db)

    private val manana = LocalDate.now().plusDays(1)
    private val inicio = LocalDateTime.of(manana, LocalTime.of(8, 0))
    private val fin = LocalDateTime.of(manana, LocalTime.of(8, 45))

    @Test fun cursoVacioEsRechazado() = runTest {
        val error = runCatching { repo.crearReserva(1, 2, "   ", inicio, fin) }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals("Debes indicar el curso", error?.message)
        verify { db wasNot Called }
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
        verify { db wasNot Called }
    }

    @Test fun reservaQueAbarcaDosDiasEsRechazada() = runTest {
        val finOtroDia = LocalDateTime.of(manana.plusDays(1), LocalTime.of(8, 45))
        val error = runCatching { repo.crearReserva(1, 2, "5°A", inicio, finOtroDia) }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals("La reserva debe estar en un mismo día", error?.message)
        verify { db wasNot Called }
    }
}
