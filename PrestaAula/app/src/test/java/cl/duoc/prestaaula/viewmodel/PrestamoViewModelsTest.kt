package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Prestamo
import cl.duoc.prestaaula.model.PrestamoDetalle
import cl.duoc.prestaaula.repository.PrestamoRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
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
import java.time.LocalDateTime

/**
 * Entrega, confirmaciones del docente y devolución, vistas desde los ViewModels.
 * Aquí se verifica que el ViewModel valide, llame al repositorio correcto y refleje
 * los errores en el estado. El cambio real de estado del equipo (PRESTADO, DISPONIBLE,
 * EN_MANTENCION) ocurre en Room y se prueba en PrestamoRepositoryInstrumentadoTest.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PrestamoViewModelsTest {

    private val repo = mockk<PrestamoRepository>()

    private val prestamoRetirado = PrestamoDetalle(
        prestamo = Prestamo(
            id = 5, equipoId = 1, docenteId = 2, curso = "5°A",
            inicio = LocalDateTime.of(2026, 12, 1, 8, 0),
            fin = LocalDateTime.of(2026, 12, 1, 8, 45),
            estado = EstadoPrestamo.RETIRADO
        ),
        equipoDescripcion = "Notebook Lenovo · NTB-001",
        docenteNombre = "Carlos Rojas"
    )

    @BeforeEach fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterEach fun tearDown() = Dispatchers.resetMain()

    // ---------------- Entrega (encargado CRA) ----------------

    @Test fun entregarRegistraElRetiroYRecargaLaLista() = runTest {
        coEvery { repo.registrarRetiro(5) } just Runs
        coEvery { repo.listarActivos() } returns emptyList()
        val vm = GestionPrestamosViewModel(repo)
        vm.entregar(5)
        advanceUntilIdle()

        coVerify { repo.registrarRetiro(5) }
        coVerify { repo.listarActivos() }
        assertNull(vm.ui.value.error)
    }

    @Test fun entregaRechazadaPorElRepositorioSeMuestraComoError() = runTest {
        coEvery { repo.registrarRetiro(5) } throws
            IllegalStateException("Solo se puede entregar una reserva vigente")
        val vm = GestionPrestamosViewModel(repo)
        vm.entregar(5)
        advanceUntilIdle()

        assertEquals("Solo se puede entregar una reserva vigente", vm.ui.value.error)
    }

    // ---------------- Confirmaciones del docente ----------------

    @Test fun confirmarRetiroRecargaLasReservasDelDocente() = runTest {
        coEvery { repo.confirmarRetiroDocente(5, 2) } just Runs
        coEvery { repo.listarPorDocente(2) } returns listOf(prestamoRetirado)
        val vm = MisReservasViewModel(repo)
        vm.confirmarRetiro(prestamoId = 5, docenteId = 2)
        advanceUntilIdle()

        coVerify { repo.confirmarRetiroDocente(5, 2) }
        assertEquals(listOf(prestamoRetirado), vm.ui.value.items)
    }

    @Test fun confirmarDevolucionSinConfirmarRetiroMuestraError() = runTest {
        coEvery { repo.confirmarDevolucionDocente(5, 2) } throws
            IllegalStateException("Primero debes confirmar el retiro del equipo")
        val vm = MisReservasViewModel(repo)
        vm.confirmarDevolucion(prestamoId = 5, docenteId = 2)
        advanceUntilIdle()

        assertEquals("Primero debes confirmar el retiro del equipo", vm.ui.value.error)
    }

    // ---------------- Devolución (encargado CRA) ----------------

    private fun TestScope.devolucionCargada(): DevolucionViewModel {
        coEvery { repo.obtenerDetalle(5) } returns prestamoRetirado
        val vm = DevolucionViewModel(repo)
        vm.cargar(5)
        advanceUntilIdle()
        return vm
    }

    @Test fun estadoInicialDeDevolucionEsBuenEstado() {
        val ui = DevolucionViewModel(repo).ui.value
        assertEquals(EstadoDevolucion.BUEN_ESTADO, ui.estado)
        assertEquals("", ui.observaciones)
        assertFalse(ui.guardado)
    }

    @Test fun devolucionEnBuenEstadoSeRegistra() = runTest {
        coEvery { repo.registrarDevolucion(any(), any(), any(), any()) } just Runs
        val vm = devolucionCargada()
        vm.guardar()
        advanceUntilIdle()

        coVerify { repo.registrarDevolucion(5, EstadoDevolucion.BUEN_ESTADO, "", null) }
        assertTrue(vm.ui.value.guardado)
    }

    @Test fun devolucionConDanoSinObservacionesMuestraError() = runTest {
        val vm = devolucionCargada()
        vm.onEstado(EstadoDevolucion.DANADO)
        vm.onObservaciones("mal") // menos de 5 caracteres
        vm.guardar()

        assertEquals("Describe el problema (mínimo 5 caracteres)", vm.ui.value.errorObservaciones)
        coVerify(exactly = 0) { repo.registrarDevolucion(any(), any(), any(), any()) }
    }

    @Test fun devolucionConDanoSeEnviaConSusObservaciones() = runTest {
        coEvery { repo.registrarDevolucion(any(), any(), any(), any()) } just Runs
        val vm = devolucionCargada()
        vm.onEstado(EstadoDevolucion.DANADO)
        vm.onObservaciones("  Pantalla trizada  ")
        vm.guardar()
        advanceUntilIdle()

        coVerify { repo.registrarDevolucion(5, EstadoDevolucion.DANADO, "Pantalla trizada", null) }
        assertTrue(vm.ui.value.guardado)
    }

    @Test fun devolucionSinConfirmacionDelDocenteMuestraError() = runTest {
        coEvery { repo.registrarDevolucion(any(), any(), any(), any()) } throws
            IllegalStateException("El docente debe confirmar la devolución antes de recibirla")
        val vm = devolucionCargada()
        vm.guardar()
        advanceUntilIdle()

        assertEquals("El docente debe confirmar la devolución antes de recibirla", vm.ui.value.error)
        assertFalse(vm.ui.value.guardado)
        assertFalse(vm.ui.value.guardando)
    }

    @Test fun guardarSinPrestamoCargadoNoHaceNada() {
        val vm = DevolucionViewModel(repo)
        vm.guardar()

        coVerify(exactly = 0) { repo.registrarDevolucion(any(), any(), any(), any()) }
        assertFalse(vm.ui.value.guardando)
    }
}
