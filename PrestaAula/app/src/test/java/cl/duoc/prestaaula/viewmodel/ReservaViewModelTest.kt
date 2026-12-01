package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.ChoqueDeHorarioException
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Formulario de reserva (ReservaViewModel): fecha, curso, selección de bloques
 * y errores que llegan desde el repositorio.
 * Herramientas: JUnit 5, MockK y kotlinx-coroutines-test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReservaViewModelTest {

    private val equipos = mockk<EquipoRepository>()
    private val prestamos = mockk<PrestamoRepository>()
    private lateinit var vm: ReservaViewModel

    private val notebook = Equipo(1, "NTB-001", "Notebook", "Lenovo")
    private val fechaFutura = LocalDate.now().plusDays(3)

    @BeforeEach fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        vm = ReservaViewModel(equipos, prestamos)
    }

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    /** Carga el equipo en el formulario, como hace la pantalla al abrirse. */
    private fun TestScope.cargarEquipo() {
        coEvery { equipos.obtener(1) } returns notebook
        vm.cargar(1)
        advanceUntilIdle()
    }

    @Test fun estadoInicialDelFormulario() {
        val ui = vm.ui.value
        assertNull(ui.equipo)
        assertEquals(LocalDate.now().format(Formatos.FECHA), ui.fechaTexto)
        assertEquals(0, ui.bloqueDesde)
        assertEquals(0, ui.bloqueHasta)
        assertEquals("", ui.curso)
        assertFalse(ui.guardado)
    }

    @Test fun cargarEquipoLoDejaEnElEstado() = runTest {
        cargarEquipo()
        assertEquals(notebook, vm.ui.value.equipo)
    }

    @Test fun cursoVacioMuestraError() = runTest {
        cargarEquipo()
        vm.onFecha(fechaFutura.format(Formatos.FECHA))
        vm.guardar(docenteId = 2)

        assertEquals("Ingresa el curso (ej: 5°A)", vm.ui.value.errorCurso)
        coVerify(exactly = 0) { prestamos.crearReserva(any(), any(), any(), any(), any()) }
    }

    @Test fun fechaConFormatoIncorrectoMuestraError() = runTest {
        cargarEquipo()
        vm.onFecha("2026-12-01") // debería ser dd/mm/aaaa
        vm.onCurso("5°A")
        vm.guardar(docenteId = 2)

        assertEquals("Usa el formato dd/mm/aaaa", vm.ui.value.errorFecha)
    }

    @Test fun fechaPasadaMuestraError() = runTest {
        cargarEquipo()
        vm.onFecha(LocalDate.now().minusDays(1).format(Formatos.FECHA))
        vm.onCurso("5°A")
        vm.guardar(docenteId = 2)

        assertEquals("La fecha no puede ser pasada", vm.ui.value.errorFecha)
        coVerify(exactly = 0) { prestamos.crearReserva(any(), any(), any(), any(), any()) }
    }

    @Test fun elegirBloqueInicialPosteriorAjustaElBloqueFinal() {
        vm.elegirDesde(3)
        assertEquals(3, vm.ui.value.bloqueDesde)
        assertEquals(3, vm.ui.value.bloqueHasta) // el final nunca queda antes del inicial
    }

    @Test fun elegirBloqueFinalAnteriorAjustaElBloqueInicial() {
        vm.elegirDesde(3)
        vm.elegirHasta(1)
        assertEquals(1, vm.ui.value.bloqueDesde)
        assertEquals(1, vm.ui.value.bloqueHasta)
    }

    @Test fun rangoDeBloquesInvalidoDesdeLaNavegacionSeIgnora() {
        vm.configurarFechaYBloques(fechaFutura.toString(), desde = 4, hasta = 2) // desde > hasta
        assertEquals(0, vm.ui.value.bloqueDesde)
        assertEquals(0, vm.ui.value.bloqueHasta)
    }

    @Test fun reservaValidaLlamaAlRepositorioConLosBloquesElegidos() = runTest {
        coEvery { prestamos.crearReserva(any(), any(), any(), any(), any()) } returns 1L
        cargarEquipo()
        vm.onFecha(fechaFutura.format(Formatos.FECHA))
        vm.elegirDesde(0)
        vm.elegirHasta(1)
        vm.onCurso(" 5°A ")
        vm.guardar(docenteId = 2)
        advanceUntilIdle()

        val inicio = LocalDateTime.of(fechaFutura, BloquesHorarios.todos[0].inicio) // 08:00
        val fin = LocalDateTime.of(fechaFutura, BloquesHorarios.todos[1].fin)       // 09:30
        coVerify { prestamos.crearReserva(1, 2, "5°A", inicio, fin) }
        assertTrue(vm.ui.value.guardado)
        assertNull(vm.ui.value.error)
    }

    @Test fun choqueDeHorarioSeMuestraComoError() = runTest {
        coEvery { prestamos.crearReserva(any(), any(), any(), any(), any()) } throws
            ChoqueDeHorarioException("El equipo ya está reservado o permanece prestado")
        cargarEquipo()
        vm.onFecha(fechaFutura.format(Formatos.FECHA))
        vm.onCurso("5°A")
        vm.guardar(docenteId = 2)
        advanceUntilIdle()

        assertEquals("El equipo ya está reservado o permanece prestado", vm.ui.value.error)
        assertFalse(vm.ui.value.guardado)
        assertFalse(vm.ui.value.guardando)
    }
}
