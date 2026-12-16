package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.CanceladasDto
import cl.duoc.prestaaula.data.remote.CatalogoDto
import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EquipoBody
import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.EquiposApi
import cl.duoc.prestaaula.data.remote.PrestamosApi
import cl.duoc.prestaaula.data.room.EquipoDao
import cl.duoc.prestaaula.data.room.EquipoEntity
import cl.duoc.prestaaula.errorHttp
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoEquipo
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import retrofit2.Response
import java.io.IOException

class EquipoRepositoryTest {

    private val api = mockk<EquiposApi>()
    private val prestamosApi = mockk<PrestamosApi>()
    private val dao = mockk<EquipoDao>(relaxUnitFun = true)
    private val repo = EquipoRepository(api, prestamosApi, dao)

    private val dto = EquipoDto(1, "NTB-001", "Notebook", "Lenovo", "DISPONIBLE", "Carro de notebooks")
    private val entidad = EquipoEntity(1, "NTB-001", "Notebook", "Lenovo", "DISPONIBLE", "Carro de notebooks")

    @AfterEach fun reiniciarConectividad() = Conectividad.marcarEnLinea()

    @Test fun listarConConexionReemplazaLaCopiaLocal() = runTest {
        coEvery { api.listar() } returns listOf(dto)
        coEvery { dao.listar() } returns listOf(entidad)

        val lista = repo.listar()

        coVerify { dao.reemplazarTodos(listOf(entidad)) }
        assertEquals("NTB-001", lista.single().codigoInterno)
        assertTrue(Conectividad.enLinea.value)
    }

    @Test fun listarSinConexionMuestraLaCopiaYAvisa() = runTest {
        coEvery { api.listar() } throws IOException("failed to connect to /127.0.0.1")
        coEvery { dao.listar() } returns listOf(entidad)

        val lista = repo.listar()

        assertEquals(1, lista.size)
        assertFalse(Conectividad.enLinea.value)
        coVerify(exactly = 0) { dao.reemplazarTodos(any()) }
    }

    @Test fun equipoEliminadoEnOtroTelefonoSeBorraDeLaCopia() = runTest {
        coEvery { api.obtener(1) } throws errorHttp(404, "El equipo no existe")
        coEvery { dao.obtener(1) } returns null

        assertNull(repo.obtener(1))
        coVerify { dao.borrar(1) }
    }

    @Test fun insertarEnviaCodigoNormalizadoYGuardaLaRespuesta() = runTest {
        val cuerpo = slot<EquipoBody>()
        coEvery { api.crear(capture(cuerpo)) } returns dto.copy(id = 7, codigoInterno = "TAB-003")

        val id = repo.insertar(Equipo(codigoInterno = " tab-003 ", tipo = "Tablet", marca = " Samsung ", ubicacion = "  "))

        assertEquals(7L, id)
        assertEquals(EquipoBody("TAB-003", "Tablet", "Samsung", null), cuerpo.captured)
        coVerify { dao.guardar(match { it.id == 7L }) }
    }

    @Test fun codigoDuplicadoMuestraElMensajeDelServidor() = runTest {
        coEvery { api.crear(any()) } throws errorHttp(409, "Ya existe un equipo con el código NTB-001")

        val error = runCatching { repo.insertar(Equipo(codigoInterno = "NTB-001", tipo = "Notebook", marca = "HP")) }
            .exceptionOrNull()

        assertEquals("Ya existe un equipo con el código NTB-001", error?.message)
    }

    @Test fun editarSinConexionNoTocaLaCopia() = runTest {
        coEvery { api.actualizar(1, any()) } throws IOException("timeout")

        val error = runCatching { repo.actualizar(Equipo(1, "NTB-001", "Notebook", "Asus")) }.exceptionOrNull()

        assertTrue(error is SinConexionException)
        coVerify(exactly = 0) { dao.guardar(any()) }
    }

    @Test fun mantencionCancelaLasReservasPendientes() = runTest {
        coEvery { api.cambiarEstado(1, any()) } returns dto.copy(estado = "EN_MANTENCION")
        coEvery { prestamosApi.cancelarReservasDeEquipo(1) } returns CanceladasDto(2)

        repo.cambiarEstado(1, EstadoEquipo.EN_MANTENCION)

        coVerify { prestamosApi.cancelarReservasDeEquipo(1) }
        coVerify { dao.guardar(match { it.estado == "EN_MANTENCION" }) }
    }

    @Test fun habilitarNoCancelaReservas() = runTest {
        coEvery { api.cambiarEstado(1, any()) } returns dto

        repo.cambiarEstado(1, EstadoEquipo.DISPONIBLE)

        coVerify(exactly = 0) { prestamosApi.cancelarReservasDeEquipo(any()) }
    }

    @Test fun eliminarBorraEnServidorYCopiaYCancelaReservas() = runTest {
        coEvery { api.eliminar(1) } returns Response.success(Unit)
        coEvery { prestamosApi.cancelarReservasDeEquipo(1) } returns CanceladasDto(0)

        repo.eliminar(1)

        coVerify { dao.borrar(1) }
        coVerify { prestamosApi.cancelarReservasDeEquipo(1) }
    }

    @Test fun eliminarEquipoPrestadoMuestraElRechazo() = runTest {
        coEvery { api.eliminar(1) } throws errorHttp(409, "No puedes eliminar un equipo prestado")

        val error = runCatching { repo.eliminar(1) }.exceptionOrNull()

        assertEquals("No puedes eliminar un equipo prestado", error?.message)
        coVerify(exactly = 0) { dao.borrar(any()) }
        coVerify(exactly = 0) { prestamosApi.cancelarReservasDeEquipo(any()) }
    }

    @Test fun buscadorDelCatalogoDevuelveLosIdQueCoinciden() = runTest {
        coEvery { api.catalogo("carro", null) } returns CatalogoDto(listOf(
            EquipoPracticaDto(1, "Notebook Lenovo", true, "Carro", "NTB-001", "Notebook", "DISPONIBLE"),
            EquipoPracticaDto(7, "Notebook Genérico", false, "Carro", "NTB-004", "Notebook", "EN_MANTENCION")
        ))

        assertEquals(setOf(1L, 7L), repo.buscarEnCatalogo("carro"))
    }
}
