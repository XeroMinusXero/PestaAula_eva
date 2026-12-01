package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.Feriado
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.model.ReservaRemota
import cl.duoc.prestaaula.repository.EquipoRemotoRepository
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.FeriadoRepository
import cl.duoc.prestaaula.repository.ReservaRemotaRepository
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * ViewModels de las pantallas conectadas por Retrofit.
 * Se simulan los repositorios remotos con MockK y se controla la corrutina con coroutines-test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RemotoViewModelsTest {

    private val equiposRemotos = mockk<EquipoRemotoRepository>()
    private val equiposLocales = mockk<EquipoRepository>()
    private val reservas = mockk<ReservaRemotaRepository>()
    private val feriados = mockk<FeriadoRepository>()

    private val notebook = Equipo(1, "NTB-001", "Notebook", "Lenovo")
    private val correo = "carlos@colegiomp.cl"

    @BeforeEach fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterEach fun tearDown() = Dispatchers.resetMain()

    // ================= Inventario en servidor =================

    @Test fun cargarMuestraLosEquiposDelServidor() = runTest {
        coEvery { equiposRemotos.listar() } returns listOf(notebook)
        val vm = EquiposRemotosViewModel(equiposRemotos, equiposLocales)

        vm.cargar()
        advanceUntilIdle()

        assertEquals(listOf(notebook), vm.ui.value.equipos)
        assertFalse(vm.ui.value.cargando)
    }

    @Test fun servidorApagadoMuestraError() = runTest {
        coEvery { equiposRemotos.listar() } throws IllegalStateException("No se pudo conectar con el microservicio de equipos")
        val vm = EquiposRemotosViewModel(equiposRemotos, equiposLocales)

        vm.cargar()
        advanceUntilIdle()

        assertEquals("No se pudo conectar con el microservicio de equipos", vm.ui.value.error)
    }

    @Test fun crearSinDatosMuestraErroresYNoLlamaAlServidor() {
        val vm = EquiposRemotosViewModel(equiposRemotos, equiposLocales)

        vm.guardar()

        assertEquals("Ingresa el código interno", vm.ui.value.errorCodigo)
        assertEquals("Ingresa la marca", vm.ui.value.errorMarca)
        coVerify(exactly = 0) { equiposRemotos.crear(any(), any(), any()) }
    }

    @Test fun guardarEquipoNuevoLoCreaEnElServidor() = runTest {
        coEvery { equiposRemotos.crear(any(), any(), any()) } returns notebook
        coEvery { equiposRemotos.listar() } returns listOf(notebook)
        val vm = EquiposRemotosViewModel(equiposRemotos, equiposLocales)
        vm.onCodigo(" NTB-001 ")
        vm.onMarca("Lenovo")

        vm.guardar()
        advanceUntilIdle()

        coVerify { equiposRemotos.crear("NTB-001", "Notebook", "Lenovo") }
        assertEquals("Equipo creado en el servidor", vm.ui.value.mensaje)
        assertNull(vm.ui.value.editandoId)
    }

    @Test fun editarUnEquipoLlamaAActualizar() = runTest {
        coEvery { equiposRemotos.actualizar(any(), any(), any(), any()) } returns notebook
        coEvery { equiposRemotos.listar() } returns listOf(notebook)
        val vm = EquiposRemotosViewModel(equiposRemotos, equiposLocales)

        vm.editar(notebook)
        vm.onMarca("Dell")
        vm.guardar()
        advanceUntilIdle()

        coVerify { equiposRemotos.actualizar(1, "NTB-001", "Notebook", "Dell") }
        coVerify(exactly = 0) { equiposRemotos.crear(any(), any(), any()) }
    }

    @Test fun eliminarBorraEnElServidorYRecarga() = runTest {
        coEvery { equiposRemotos.eliminar(1) } returns Unit
        coEvery { equiposRemotos.listar() } returns emptyList()
        val vm = EquiposRemotosViewModel(equiposRemotos, equiposLocales)

        vm.eliminar(notebook)
        advanceUntilIdle()

        coVerify { equiposRemotos.eliminar(1) }
        assertTrue(vm.ui.value.equipos.isEmpty())
    }

    @Test fun copiarAlInventarioLocalOmiteLosQueYaExisten() = runTest {
        val tablet = Equipo(2, "TAB-001", "Tablet", "Samsung")
        coEvery { equiposRemotos.listar() } returns listOf(notebook, tablet)
        coEvery { equiposLocales.insertar(match { it.codigoInterno == "NTB-001" }) } throws
            IllegalArgumentException("Ya existe un equipo con el código NTB-001")
        coEvery { equiposLocales.insertar(match { it.codigoInterno == "TAB-001" }) } returns 10L
        val vm = EquiposRemotosViewModel(equiposRemotos, equiposLocales)

        vm.copiarAlInventarioLocal()
        advanceUntilIdle()

        assertEquals("Se agregaron 1 equipos al inventario local", vm.ui.value.mensaje)
    }

    // ================= Reservas en servidor + feriados =================

    private val fechaFutura = LocalDate.now().plusDays(10)

    private fun vmReservas() = ReservasRemotasViewModel(reservas, equiposRemotos, feriados)

    private fun ReservasRemotasViewModel.prepararFormulario() {
        elegirEquipo(1)
        onFecha(fechaFutura.format(Formatos.FECHA))
        onCurso("5°A")
    }

    @Test fun reservaSinCursoMuestraError() {
        val vm = vmReservas()
        vm.elegirEquipo(1)
        vm.onFecha(fechaFutura.format(Formatos.FECHA))

        vm.reservar(correo)

        assertEquals("Ingresa el curso (ej: 5°A)", vm.ui.value.error)
    }

    @Test fun reservaEnFeriadoEsRechazadaSinLlamarAlMicroservicio() = runTest {
        coEvery { feriados.buscar(fechaFutura) } returns Feriado(fechaFutura, "Navidad")
        val vm = vmReservas()
        vm.prepararFormulario()

        vm.reservar(correo)
        advanceUntilIdle()

        assertTrue(vm.ui.value.error!!.contains("es feriado (Navidad)"))
        coVerify(exactly = 0) { reservas.crear(any(), any(), any(), any(), any()) }
    }

    @Test fun reservaEnDiaHabilSeGuardaEnElServidor() = runTest {
        val reserva = ReservaRemota(3, 1, correo, "5°A",
            LocalDateTime.of(fechaFutura, java.time.LocalTime.of(8, 0)),
            LocalDateTime.of(fechaFutura, java.time.LocalTime.of(8, 45)), cancelada = false)
        coEvery { feriados.buscar(fechaFutura) } returns null
        coEvery { reservas.crear(any(), any(), any(), any(), any()) } returns reserva
        coEvery { equiposRemotos.listar() } returns listOf(notebook)
        coEvery { reservas.listarPorDocente(correo) } returns listOf(reserva)
        val vm = vmReservas()
        vm.prepararFormulario()

        vm.reservar(correo)
        advanceUntilIdle()

        coVerify { reservas.crear(1, correo, "5°A", reserva.inicio, reserva.fin) }
        assertEquals("Reserva guardada en el servidor", vm.ui.value.mensaje)
        assertEquals(listOf(reserva), vm.ui.value.reservas)
    }

    @Test fun siLaApiDeFeriadosFallaSeAvisaYSeIntentaReservar() = runTest {
        coEvery { feriados.buscar(any()) } throws IllegalStateException("No se pudo conectar con la API de feriados")
        coEvery { reservas.crear(any(), any(), any(), any(), any()) } throws
            IllegalStateException("El equipo ya está reservado en ese horario")
        val vm = vmReservas()
        vm.prepararFormulario()

        vm.reservar(correo)
        advanceUntilIdle()

        assertTrue(vm.ui.value.aviso!!.startsWith("No se pudo verificar si es feriado"))
        assertEquals("El equipo ya está reservado en ese horario", vm.ui.value.error)
    }

    // ================= Feriados =================

    @Test fun pantallaDeFeriadosCargaLaListaDelAnio() = runTest {
        val navidad = Feriado(LocalDate.of(2030, 12, 25), "Navidad")
        coEvery { feriados.feriados(2030) } returns listOf(navidad)
        val vm = FeriadosViewModel(feriados)

        vm.cargar(2030)
        advanceUntilIdle()

        assertEquals(2030, vm.ui.value.anio)
        assertEquals(listOf(navidad), vm.ui.value.feriados)
    }
}
