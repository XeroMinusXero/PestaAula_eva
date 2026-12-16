package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.ChoqueDeHorarioException
import cl.duoc.prestaaula.model.Disponibilidad
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Feriado
import cl.duoc.prestaaula.model.Prestamo
import cl.duoc.prestaaula.model.PrestamoDetalle
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.FeriadoRepository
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
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Pantalla "Pedir equipo": búsqueda en cascada (tipo -> texto -> equipo), disponibilidad
 * según fecha y bloques, bloqueo por feriado (API externa) y confirmación de la reserva.
 * Herramientas: JUnit 5, MockK (repositorios simulados) y kotlinx-coroutines-test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PedirEquipoViewModelTest {

    private val equipos = mockk<EquipoRepository>()
    private val prestamos = mockk<PrestamoRepository>()
    private val feriados = mockk<FeriadoRepository>()
    private lateinit var vm: PedirEquipoViewModel

    private val notebookLenovo = Equipo(1, "NTB-001", "Notebook", "Lenovo", ubicacion = "Carro de notebooks")
    private val notebookDell = Equipo(2, "NTB-003", "Notebook", "Dell", ubicacion = "Carro de notebooks")
    private val proyector = Equipo(3, "PRY-001", "Proyector", "Epson", ubicacion = "Biblioteca CRA")
    private val tabletMantencion = Equipo(4, "TAB-001", "Tablet", "Samsung", EstadoEquipo.EN_MANTENCION)

    private val fechaFutura = LocalDate.now().plusDays(7)

    /** El proyector está reservado por Ana en el horario consultado. */
    private val reservaDeAna = PrestamoDetalle(
        prestamo = Prestamo(
            id = 9, equipoId = 3, docenteId = 5, curso = "6°B",
            inicio = LocalDateTime.of(fechaFutura, BloquesHorarios.todos[0].inicio),
            fin = LocalDateTime.of(fechaFutura, BloquesHorarios.todos[0].fin),
            estado = EstadoPrestamo.RESERVADO
        ),
        equipoDescripcion = "Proyector Epson · PRY-001",
        docenteNombre = "Ana Pérez"
    )

    @BeforeEach fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { equipos.listar() } returns listOf(notebookLenovo, notebookDell, proyector, tabletMantencion)
        coEvery { prestamos.activosConDocenteEnRango(any(), any()) } returns listOf(reservaDeAna)
        coEvery { feriados.buscar(any()) } returns null
        // Por defecto el buscador del servidor no responde: se usa el filtro local.
        coEvery { equipos.buscarEnCatalogo(any()) } throws IOException("sin conexión")
        vm = PedirEquipoViewModel(equipos, prestamos, feriados)
    }

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.irAFechaFutura() {
        vm.elegirFecha(fechaFutura)
        advanceUntilIdle()
    }

    private fun estadoDe(id: Long) = vm.ui.value.equipos.first { it.equipo.id == id }.estado

    // ---------------- Disponibilidad ----------------

    @Test fun cargarCalculaLaDisponibilidadDeCadaEquipo() = runTest {
        irAFechaFutura()

        assertEquals(Disponibilidad.LIBRE, estadoDe(1))
        assertEquals(Disponibilidad.OCUPADO, estadoDe(3))
        assertEquals(Disponibilidad.EN_MANTENCION, estadoDe(4))
        assertEquals("Ana Pérez", vm.ui.value.equipos.first { it.equipo.id == 3L }.docenteResponsable)
    }

    @Test fun losTiposSalenDelInventario() = runTest {
        irAFechaFutura()
        assertEquals(listOf("Notebook", "Proyector", "Tablet"), vm.ui.value.tipos)
    }

    // ---------------- Búsqueda en cascada ----------------

    @Test fun elegirTipoFiltraLosResultados() = runTest {
        irAFechaFutura()

        vm.elegirTipo("Notebook")

        assertEquals(listOf(1L, 2L), vm.ui.value.resultados.map { it.equipo.id })
    }

    @Test fun laBusquedaFiltraDentroDelTipoElegido() = runTest {
        irAFechaFutura()

        vm.elegirTipo("Notebook")
        vm.onBusqueda("dell")

        assertEquals(listOf(2L), vm.ui.value.resultados.map { it.equipo.id })
    }

    @Test fun laBusquedaIgnoraMayusculasYTildesYBuscaPorSala() = runTest {
        irAFechaFutura()

        vm.onBusqueda("BIBLIOTECA")

        assertEquals(listOf(3L), vm.ui.value.resultados.map { it.equipo.id })
    }

    @Test fun losEquiposLibresAparecenPrimero() = runTest {
        irAFechaFutura()

        val primero = vm.ui.value.resultados.first()

        assertEquals(Disponibilidad.LIBRE, primero.estado)
    }

    @Test fun noSePuedeElegirUnEquipoOcupado() = runTest {
        irAFechaFutura()

        vm.elegirEquipo(3)

        assertNull(vm.ui.value.equipoId)
        assertEquals("Ese equipo no está disponible en el horario elegido", vm.ui.value.error)
    }

    @Test fun elegirUnEquipoLibreLoDejaSeleccionado() = runTest {
        irAFechaFutura()

        vm.elegirEquipo(1)

        assertEquals(notebookLenovo, vm.ui.value.elegido?.equipo)
    }

    // ---------------- Fecha y feriados ----------------

    @Test fun fechaPasadaSeRechaza() {
        vm.elegirFecha(LocalDate.now().minusDays(1))
        assertEquals("Elige una fecha desde hoy", vm.ui.value.error)
    }

    @Test fun elegirBloqueFinalAnteriorAjustaElInicial() = runTest {
        vm.elegirDesde(3)
        vm.elegirHasta(1)
        advanceUntilIdle()

        assertEquals(1, vm.ui.value.bloqueDesde)
        assertEquals(1, vm.ui.value.bloqueHasta)
    }

    @Test fun feriadoBloqueaLaReservaSinLlamarAlRepositorio() = runTest {
        coEvery { feriados.buscar(fechaFutura) } returns Feriado(fechaFutura, "Navidad")
        irAFechaFutura()
        vm.elegirEquipo(1)
        vm.onCurso("5°A")

        vm.confirmar(docenteId = 2)

        assertEquals("Navidad", vm.ui.value.feriado?.nombre)
        assertTrue(vm.ui.value.error!!.contains("es feriado (Navidad)"))
        coVerify(exactly = 0) { prestamos.crearReserva(any(), any(), any(), any(), any()) }
    }

    @Test fun siLaApiDeFeriadosFallaSeAvisaPeroSePuedeSeguir() = runTest {
        coEvery { feriados.buscar(any()) } throws IOException("sin red")

        irAFechaFutura()

        assertNotNull(vm.ui.value.avisoFeriado)
        assertNull(vm.ui.value.feriado)
    }

    // ---------------- Confirmación ----------------

    @Test fun confirmarSinEquipoMuestraError() = runTest {
        irAFechaFutura()
        vm.onCurso("5°A")

        vm.confirmar(docenteId = 2)

        assertEquals("Elige un equipo", vm.ui.value.error)
    }

    @Test fun confirmarSinCursoMuestraError() = runTest {
        irAFechaFutura()
        vm.elegirEquipo(1)

        vm.confirmar(docenteId = 2)

        assertEquals("Elige el curso", vm.ui.value.errorCurso)
        coVerify(exactly = 0) { prestamos.crearReserva(any(), any(), any(), any(), any()) }
    }

    @Test fun reservaValidaSeGuardaYLimpiaElFormulario() = runTest {
        coEvery { prestamos.crearReserva(any(), any(), any(), any(), any()) } returns 10L
        irAFechaFutura()
        vm.elegirEquipo(1)
        vm.onCurso(" 5°A ")

        vm.confirmar(docenteId = 2)
        advanceUntilIdle()

        val inicio = LocalDateTime.of(fechaFutura, BloquesHorarios.todos[0].inicio)
        val fin = LocalDateTime.of(fechaFutura, BloquesHorarios.todos[0].fin)
        coVerify { prestamos.crearReserva(1, 2, "5°A", inicio, fin) }
        assertTrue(vm.ui.value.reservaConfirmada!!.contains("NTB-001"))
        assertNull(vm.ui.value.equipoId)
        assertEquals("", vm.ui.value.curso)
    }

    @Test fun errorDelRepositorioSeMuestraEnPantalla() = runTest {
        coEvery { prestamos.crearReserva(any(), any(), any(), any(), any()) } throws
            ChoqueDeHorarioException("El equipo ya está reservado o permanece prestado")
        irAFechaFutura()
        vm.elegirEquipo(1)
        vm.onCurso("5°A")

        vm.confirmar(docenteId = 2)
        advanceUntilIdle()

        assertEquals("El equipo ya está reservado o permanece prestado", vm.ui.value.error)
        assertNull(vm.ui.value.reservaConfirmada)
    }

    // ---------------- Buscador del catálogo y cursos ----------------

    @Test fun elBuscadorDelServidorDefineLosResultados() = runTest {
        coEvery { equipos.buscarEnCatalogo("carro") } returns setOf(2L)
        irAFechaFutura()

        vm.onBusqueda("carro")
        // Al instante filtra con la copia local (los dos notebooks están en el carro)...
        assertEquals(listOf(1L, 2L), vm.ui.value.resultados.map { it.equipo.id })
        advanceUntilIdle()
        // ...y cuando responde ms-equipos, se usa su resultado.
        assertEquals(listOf(2L), vm.ui.value.resultados.map { it.equipo.id })
        coVerify { equipos.buscarEnCatalogo("carro") }
    }

    @Test fun sinConexionElBuscadorUsaLaCopiaLocal() = runTest {
        irAFechaFutura()

        vm.onBusqueda("epson")
        advanceUntilIdle()

        assertNull(vm.ui.value.idsBusquedaServidor)
        assertEquals(listOf(3L), vm.ui.value.resultados.map { it.equipo.id })
    }

    @Test fun textoVacioNoConsultaAlServidor() = runTest {
        irAFechaFutura()

        vm.onBusqueda("")
        advanceUntilIdle()

        coVerify(exactly = 0) { equipos.buscarEnCatalogo(any()) }
    }

    @Test fun cursoFueraDeLaListaSeRechaza() = runTest {
        irAFechaFutura()
        vm.elegirEquipo(1)
        vm.onCurso("3°M")

        vm.confirmar(docenteId = 2)

        assertEquals("Elige un curso de la lista (1°A a 8°C)", vm.ui.value.errorCurso)
        coVerify(exactly = 0) { prestamos.crearReserva(any(), any(), any(), any(), any()) }
    }
}
