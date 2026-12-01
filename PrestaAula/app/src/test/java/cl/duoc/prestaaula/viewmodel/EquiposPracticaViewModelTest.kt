package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EstadoRemoto
import cl.duoc.prestaaula.repository.EquiposPracticaRepository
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Catálogo de práctica del profesor (API EduForal, Ruta C del taller).
 * Se simula el repositorio con MockK y se verifica cada estado: Cargando, Datos, Vacio y Error.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EquiposPracticaViewModelTest {

    private val repo = mockk<EquiposPracticaRepository>()
    private lateinit var vm: EquiposPracticaViewModel

    private val notebook = EquipoPracticaDto(1, "Notebook de aula", disponible = true, ubicacion = null)
    private val proyector = EquipoPracticaDto(2, "Proyector", disponible = false, ubicacion = "Sala B-201")

    private fun errorHttp(codigo: Int) =
        HttpException(Response.error<Any>(codigo, "{}".toResponseBody("application/json".toMediaType())))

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
        coEvery { repo.listar(null, null) } coAnswers {
            delay(500) // simula la demora de la red
            listOf(notebook, proyector)
        }

        vm.cargarLista()
        runCurrent() // la corrutina empezó, pero el servidor aún no responde
        assertEquals(EstadoRemoto.Cargando, vm.lista.value)

        advanceUntilIdle()

        assertEquals(EstadoRemoto.Datos(listOf(notebook, proyector)), vm.lista.value)
    }

    @Test fun buscarEnviaElTextoYElFiltroDeDisponibles() = runTest {
        coEvery { repo.listar("notebook", true) } returns listOf(notebook)

        vm.buscar("  notebook ", soloDisponibles = true)
        advanceUntilIdle()

        coVerify { repo.listar("notebook", true) }
        assertEquals(EstadoRemoto.Datos(listOf(notebook)), vm.lista.value)
    }

    @Test fun busquedaSinCoincidenciasEsVacioNoError() = runTest {
        coEvery { repo.listar(any(), any()) } returns emptyList()

        vm.buscar("zzz", soloDisponibles = false)
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Vacio, vm.lista.value)
    }

    @Test fun textoDemasiadoLargoSeRechazaSinConsultar() {
        vm.buscar("x".repeat(81), soloDisponibles = false)

        assertEquals(EstadoRemoto.Error("Escribe hasta 80 caracteres."), vm.lista.value)
        coVerify(exactly = 0) { repo.listar(any(), any()) }
    }

    @Test fun filtroIncorrectoHttp400MuestraMensaje() = runTest {
        coEvery { repo.listar(any(), any()) } throws errorHttp(400)

        vm.cargarLista()
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Error("Revisa el filtro ingresado."), vm.lista.value)
    }

    @Test fun sinConexionMuestraErrorDeRed() = runTest {
        coEvery { repo.listar(any(), any()) } throws IOException("Unable to resolve host")

        vm.cargarLista()
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Error("No se pudo conectar. Revisa la conexión e intenta de nuevo."), vm.lista.value)
    }

    @Test fun jsonConOtroFormatoMuestraError() = runTest {
        coEvery { repo.listar(any(), any()) } throws JsonDataException("Required value 'nombre' missing")

        vm.cargarLista()
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Error("La respuesta no tiene el formato que espera la app."), vm.lista.value)
    }

    @Test fun detalleConsultaPorIdAlServidor() = runTest {
        coEvery { repo.obtener(2) } returns proyector

        vm.abrirDetalle(2)
        advanceUntilIdle()

        coVerify { repo.obtener(2) }
        assertEquals(EstadoRemoto.Datos(proyector), vm.detalle.value)
    }

    @Test fun idInexistenteHttp404MuestraNoEncontrado() = runTest {
        coEvery { repo.obtener(99999) } throws errorHttp(404)

        vm.abrirDetalle(99999)
        advanceUntilIdle()

        assertEquals(EstadoRemoto.Error("El registro que buscas no está en el catálogo."), vm.detalle.value)
    }

    @Test fun ubicacionNullSeMuestraComoSinInformar() {
        assertEquals("Ubicación sin informar", notebook.ubicacionVisible())
        assertEquals("Sala B-201", proyector.ubicacionVisible())
    }
}
