package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.repository.EquipoRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Inventario local (InventarioViewModel): carga y cambios de estado.
 * El formulario de registro de equipos se prueba en FormulariosViewModelTest.
 * Herramientas: JUnit 5, MockK (simula EquipoRepository) y kotlinx-coroutines-test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InventarioViewModelTest {

    private val repo = mockk<EquipoRepository>()

    @BeforeEach fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterEach fun tearDown() = Dispatchers.resetMain()







    // ---------------- Inventario ----------------

    @Test fun cargarInventarioActualizaLaLista() = runTest {
        val lista = listOf(Equipo(1, "NTB-001", "Notebook", "Lenovo"))
        coEvery { repo.listar() } returns lista
        val vm = InventarioViewModel(repo)
        vm.cargar()
        advanceUntilIdle()

        assertEquals(lista, vm.ui.value.equipos)
        assertFalse(vm.ui.value.cargando)
    }

    @Test fun equipoPrestadoNoPuedeEnviarseAMantencion() {
        val vm = InventarioViewModel(repo)
        vm.alternarMantencion(Equipo(1, "NTB-001", "Notebook", "Lenovo", EstadoEquipo.PRESTADO))

        assertEquals("No se puede cambiar el estado de un equipo prestado", vm.ui.value.error)
        coVerify(exactly = 0) { repo.cambiarEstado(any(), any()) }
    }

    @Test fun equipoDisponibleSeEnviaAMantencion() = runTest {
        coEvery { repo.cambiarEstado(1, EstadoEquipo.EN_MANTENCION) } just Runs
        coEvery { repo.listar() } returns emptyList()
        val vm = InventarioViewModel(repo)
        vm.alternarMantencion(Equipo(1, "NTB-001", "Notebook", "Lenovo", EstadoEquipo.DISPONIBLE))
        advanceUntilIdle()

        coVerify { repo.cambiarEstado(1, EstadoEquipo.EN_MANTENCION) }
        coVerify { repo.listar() } // después de cambiar, recarga el inventario
    }

    @Test fun equipoEnMantencionVuelveADisponible() = runTest {
        coEvery { repo.cambiarEstado(1, EstadoEquipo.DISPONIBLE) } just Runs
        coEvery { repo.listar() } returns emptyList()
        val vm = InventarioViewModel(repo)
        vm.alternarMantencion(Equipo(1, "NTB-001", "Notebook", "Lenovo", EstadoEquipo.EN_MANTENCION))
        advanceUntilIdle()

        coVerify { repo.cambiarEstado(1, EstadoEquipo.DISPONIBLE) }
    }
}
