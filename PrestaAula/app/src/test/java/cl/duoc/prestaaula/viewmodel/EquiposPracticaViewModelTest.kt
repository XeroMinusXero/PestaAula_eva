package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EstadoRemoto
import cl.duoc.prestaaula.errorHttp
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.ui.screens.ubicacionVisible
import com.squareup.moshi.JsonDataException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

/**
 * Catálogo: ms-equipos publica todo el inventario (incluidos los equipos que trae de la API
 * del profesor) con el contrato de la API del profesor. Se simula EquipoRepository con MockK:
 * Cargando, Datos, Vacio, Error y detalle por id.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EquiposPracticaViewModelTest {

    private val repo = mockk<EquipoRepository>()
    private lateinit var vm: EquiposPracticaViewModel

    private val notebook = EquipoPracticaDto(1, "Notebook Lenovo", true, null, "NTB-001", "Notebook", "DISPONIBLE")
    private val proyector = EquipoPracticaDto(2, "Proyector Genérico", false, "Sala B-201", "PRY-003", "Proyector", "EN_MANTENCION")

    @BeforeEach fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        vm = EquiposPracticaViewModel(repo)
    }

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    @Test fun estadoInicialEsInicio() {
        assertEquals(EstadoRemoto.Inicio, vm.lista.value)
        assertEquals(EstadoRemoto.Inicio, vm.detalle.value)
    }

    @Test fun cargarListaPasaPorCargandoYLuegoMuestraDatos() = runTest {
        coEvery { repo.catalogo(null, null) } coAnswers {
            delay(500) // simula la demora de la red
            listOf(notebook, proyector)
        }

        vm.cargarLista()
        runCurrent()
        assertEquals(EstadoRemoto.Cargando, vm.lista.value)

        advanceUntilIdle()
        assertEquals(EstadoRemoto.Datos(listOf(notebook, proyector)), vm.lista.value)
    }

    @Test fun buscarEnviaElTextoYElFiltroDeDisponibles() = runTest {
        coEvery { repo.catalogo("notebook", true) } returns listOf(notebook)

        vm.buscar("  notebook ", soloDisponibles = true)
        advanceUntilIdle()

        coVerify { repo.catalogo("notebook", true) }
        assertEquals(EstadoRemoto.Datos(listOf(notebook)), vm.lista.value)
    }

    @Test fun busquedaSinCoincidenciasEsVacioNoError() = runTest {
        coEvery { repo.catalogo(any(), any()) } returns emptyList()

        vm.buscar("zzz", soloDisponibles = false)
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Vacio, vm.lista.value)
    }

    @Test fun textoDemasiadoLargoSeRechazaSinConsultar() {
        vm.buscar("x".repeat(81), soloDisponibles = false)

        assertEquals(EstadoRemoto.Error("Escribe hasta 80 caracteres."), vm.lista.value)
        coVerify(exactly = 0) { repo.catalogo(any(), any()) }
    }

    @Test fun filtroIncorrectoHttp400MuestraMensaje() = runTest {
        coEvery { repo.catalogo(any(), any()) } throws errorHttp(400)

        vm.cargarLista()
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Error("Revisa el filtro ingresado."), vm.lista.value)
    }

    @Test fun servidorConProblemasMuestraSuMensaje() = runTest {
        coEvery { repo.catalogo(any(), any()) } throws errorHttp(503, "El servicio de equipos no responde")

        vm.cargarLista()
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Error("El servicio de equipos no responde"), vm.lista.value)
    }

    @Test fun sinConexionMuestraErrorDeRed() = runTest {
        coEvery { repo.catalogo(any(), any()) } throws IOException("failed to connect")

        vm.cargarLista()
        advanceUntilIdle()

        assertEquals(
            EstadoRemoto.Error("No se pudo conectar con el servidor del colegio. Revisa la conexión e intenta de nuevo."),
            vm.lista.value
        )
    }

    @Test fun jsonConOtroFormatoMuestraError() = runTest {
        coEvery { repo.catalogo(any(), any()) } throws JsonDataException("Required value 'nombre' missing")

        vm.cargarLista()
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Error("La respuesta no tiene el formato que espera la app."), vm.lista.value)
    }

    @Test fun detalleConsultaPorIdAlServidor() = runTest {
        coEvery { repo.detalleCatalogo(2) } returns proyector

        vm.abrirDetalle(2)
        advanceUntilIdle()

        coVerify { repo.detalleCatalogo(2) }
        assertEquals(EstadoRemoto.Datos(proyector), vm.detalle.value)
    }

    @Test fun idInexistenteHttp404MuestraNoEncontrado() = runTest {
        coEvery { repo.detalleCatalogo(99999) } throws errorHttp(404)

        vm.abrirDetalle(99999)
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Error("El registro que buscas no está en el catálogo."), vm.detalle.value)
    }

    @Test fun ubicacionNullSeMuestraComoSinInformar() {
        assertEquals("Ubicación sin informar", notebook.ubicacionVisible())
        assertEquals("Sala B-201", proyector.ubicacionVisible())
    }
}
