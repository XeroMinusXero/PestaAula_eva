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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Inventario (InventarioViewModel): carga y cambios de estado; y el formulario en modo
 * edición / eliminación (EquipoFormViewModel). El registro nuevo se prueba en FormulariosViewModelTest.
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

    // ---------------- Editar y eliminar (formulario) ----------------

    private val notebook = Equipo(1, "NTB-001", "Notebook", "Lenovo", EstadoEquipo.DISPONIBLE, "Carro")

    @Test fun editarCargaLosDatosActualesDelEquipo() = runTest {
        coEvery { repo.obtener(1) } returns notebook
        val vm = EquipoFormViewModel(repo)

        vm.cargar(1)
        advanceUntilIdle()

        assertTrue(vm.ui.value.editando)
        assertEquals("NTB-001", vm.ui.value.codigo)
        assertEquals("Carro", vm.ui.value.ubicacion)
    }

    @Test fun guardarEnModoEdicionActualizaEnVezDeInsertar() = runTest {
        coEvery { repo.obtener(1) } returns notebook
        coEvery { repo.actualizar(any()) } returns notebook.copy(marca = "Asus")
        val vm = EquipoFormViewModel(repo)
        vm.cargar(1)
        advanceUntilIdle()

        vm.onMarca("Asus")
        vm.guardar()
        advanceUntilIdle()

        coVerify { repo.actualizar(match { it.id == 1L && it.marca == "Asus" }) }
        coVerify(exactly = 0) { repo.insertar(any()) }
        assertTrue(vm.ui.value.guardado)
    }

    @Test fun equipoQueYaNoExisteMuestraError() = runTest {
        coEvery { repo.obtener(9) } returns null
        val vm = EquipoFormViewModel(repo)

        vm.cargar(9)
        advanceUntilIdle()

        assertEquals("El equipo ya no existe", vm.ui.value.error)
    }

    @Test fun eliminarEquipoDisponible() = runTest {
        coEvery { repo.obtener(1) } returns notebook
        coEvery { repo.eliminar(1) } just Runs
        val vm = EquipoFormViewModel(repo)
        vm.cargar(1)
        advanceUntilIdle()

        vm.eliminar()
        advanceUntilIdle()

        coVerify { repo.eliminar(1) }
        assertTrue(vm.ui.value.eliminado)
    }

    @Test fun equipoPrestadoNoSeEliminaDesdeLaApp() = runTest {
        coEvery { repo.obtener(1) } returns notebook.copy(estado = EstadoEquipo.PRESTADO)
        val vm = EquipoFormViewModel(repo)
        vm.cargar(1)
        advanceUntilIdle()

        vm.eliminar()

        assertEquals("No puedes eliminar un equipo prestado", vm.ui.value.error)
        coVerify(exactly = 0) { repo.eliminar(any()) }
    }

    @Test fun eliminarSinConexionMuestraElAviso() = runTest {
        coEvery { repo.obtener(1) } returns notebook
        coEvery { repo.eliminar(1) } throws cl.duoc.prestaaula.repository.SinConexionException("eliminar equipos")
        val vm = EquipoFormViewModel(repo)
        vm.cargar(1)
        advanceUntilIdle()

        vm.eliminar()
        advanceUntilIdle()

        assertTrue(vm.ui.value.error!!.contains("necesitas conexión"))
        assertFalse(vm.ui.value.eliminado)
    }

    // ---------------- Códigos registrados (sin duplicados) ----------------

    private val registrados = listOf(
        notebook,
        Equipo(2, "NTB-002", "Notebook", "HP"),
        Equipo(3, "PRY-001", "Proyector", "Epson")
    )

    @Test fun sugiereElSiguienteCodigoDelTipo() = runTest {
        coEvery { repo.listar() } returns registrados
        val vm = EquipoFormViewModel(repo)
        vm.cargarRegistrados()
        advanceUntilIdle()

        vm.onTipo("Notebook")
        assertEquals("NTB-003", vm.ui.value.codigoSugerido)
        assertEquals(listOf("NTB-001", "NTB-002"), vm.ui.value.codigosDelTipo.map { it.codigoInterno })

        vm.usarCodigoSugerido()
        assertEquals("NTB-003", vm.ui.value.codigo)
    }

    @Test fun codigoRepetidoSeMarcaAlInstanteYNoSeGuarda() = runTest {
        coEvery { repo.listar() } returns registrados
        val vm = EquipoFormViewModel(repo)
        vm.cargarRegistrados()
        advanceUntilIdle()

        vm.onCodigo("ntb-002")
        vm.onMarca("Dell")
        assertEquals("NTB-002", vm.ui.value.codigoDuplicado?.codigoInterno)

        vm.guardar()
        advanceUntilIdle()

        assertEquals("NTB-002 ya está registrado (Notebook HP)", vm.ui.value.errorCodigo)
        coVerify(exactly = 0) { repo.insertar(any()) }
    }

    @Test fun alEditarSuPropioCodigoNoCuentaComoRepetido() = runTest {
        coEvery { repo.listar() } returns registrados
        coEvery { repo.obtener(1) } returns notebook
        val vm = EquipoFormViewModel(repo)
        vm.cargarRegistrados()
        vm.cargar(1)
        advanceUntilIdle()

        assertNull(vm.ui.value.codigoDuplicado)
    }
}
