package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Prestamo
import cl.duoc.prestaaula.model.PrestamoDetalle
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.HorarioRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Buscador de Disponibilidad (CRA, UTP y Finanzas) y "Mi perfil" del docente. */
@OptIn(ExperimentalCoroutinesApi::class)
class DisponibilidadYPerfilViewModelTest {

    private val equipos = mockk<EquipoRepository>()
    private val prestamos = mockk<PrestamoRepository>()
    private val horarios = mockk<HorarioRepository>()

    @BeforeEach fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterEach fun tearDown() = Dispatchers.resetMain()

    // ---------------- Disponibilidad ----------------

    private fun disponibilidadCargada(): DisponibilidadViewModel {
        coEvery { equipos.listar() } returns listOf(
            Equipo(1, "NTB-001", "Notebook", "Lenovo", ubicacion = "Carro de notebooks"),
            Equipo(2, "PRY-001", "Proyector", "Epson", ubicacion = "Biblioteca CRA"),
            Equipo(3, "TAB-001", "Tablet", "Samsung", ubicacion = "Biblioteca CRA")
        )
        coEvery { prestamos.activosConDocenteEnRango(any(), any()) } returns emptyList()
        return DisponibilidadViewModel(equipos, prestamos)
    }

    @Test fun buscarPorCodigo() = runTest {
        val vm = disponibilidadCargada()
        vm.cargar()
        advanceUntilIdle()

        vm.onBusqueda("pry")

        assertEquals(listOf(2L), vm.ui.value.visibles.map { it.equipo.id })
    }

    @Test fun buscarPorSalaSinTildesNiMayusculas() = runTest {
        val vm = disponibilidadCargada()
        vm.cargar()
        advanceUntilIdle()

        vm.onBusqueda("BIBLIOTÉCA")

        assertEquals(listOf(2L, 3L), vm.ui.value.visibles.map { it.equipo.id })
    }

    @Test fun laBusquedaSeCombinaConElFiltroDeTipo() = runTest {
        val vm = disponibilidadCargada()
        vm.cargar()
        advanceUntilIdle()

        vm.onBusqueda("biblioteca")
        vm.filtrar("Tablet")

        assertEquals(listOf(3L), vm.ui.value.visibles.map { it.equipo.id })
    }

    // ---------------- Mi perfil ----------------

    private val carlos = Usuario(2, "Carlos Rojas", "carlos@colegiomp.cl", Rol.DOCENTE)
    private val manana = LocalDate.now().plusDays(1)

    private fun reserva(id: Long, estado: EstadoPrestamo, dias: Long) = PrestamoDetalle(
        prestamo = Prestamo(
            id = id, equipoId = 1, docenteId = 2, curso = "5°A",
            inicio = LocalDateTime.of(manana.plusDays(dias), BloquesHorarios.todos[0].inicio),
            fin = LocalDateTime.of(manana.plusDays(dias), BloquesHorarios.todos[0].fin),
            estado = estado
        ),
        equipoDescripcion = "Notebook Lenovo · NTB-001",
        docenteNombre = "Carlos Rojas"
    )

    @Test fun perfilDelDocenteResumeSoloSusDatos() = runTest {
        coEvery { horarios.listar(2) } returns mapOf(1 to setOf(0, 1), 3 to setOf(4))
        coEvery { prestamos.listarPorDocente(2) } returns listOf(
            reserva(1, EstadoPrestamo.RESERVADO, 3),
            reserva(2, EstadoPrestamo.RESERVADO, 1),
            reserva(3, EstadoPrestamo.DEVUELTO, -5)
        )
        val vm = PerfilViewModel(horarios, prestamos)

        vm.cargar(carlos)
        advanceUntilIdle()

        assertEquals(3, vm.ui.value.bloquesSemana)
        assertEquals(2, vm.ui.value.activas)
        assertEquals(1, vm.ui.value.devueltas)
        assertEquals(2L, vm.ui.value.proxima?.prestamo?.id) // la más cercana
        coVerify { prestamos.listarPorDocente(2) } // nunca consulta a otros docentes
    }

    @Test fun perfilDeOtroRolNoConsultaReservas() = runTest {
        val vm = PerfilViewModel(horarios, prestamos)

        vm.cargar(Usuario(1, "Marta Soto", "cra@colegiomp.cl", Rol.ENCARGADO_CRA))
        advanceUntilIdle()

        coVerify(exactly = 0) { prestamos.listarPorDocente(any()) }
    }
}
