package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.EquipoDto
import cl.duoc.prestaaula.data.remote.EquipoRequestDto
import cl.duoc.prestaaula.data.remote.EquiposApi
import cl.duoc.prestaaula.data.remote.FeriadoDto
import cl.duoc.prestaaula.data.remote.FeriadosApi
import cl.duoc.prestaaula.data.remote.ReservaDto
import cl.duoc.prestaaula.data.remote.ReservaRequestDto
import cl.duoc.prestaaula.data.remote.ReservasApi
import cl.duoc.prestaaula.model.EstadoEquipo
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Repositorios que usan Retrofit. Las interfaces EquiposApi, ReservasApi y FeriadosApi
 * se simulan con MockK: no se necesita internet ni los microservicios encendidos.
 */
class RepositoriosRemotosTest {

    private val equiposApi = mockk<EquiposApi>()
    private val reservasApi = mockk<ReservasApi>()
    private val feriadosApi = mockk<FeriadosApi>()

    /** Simula la respuesta de error que envía Spring Boot: {"mensaje": "..."} */
    private fun errorHttp(codigo: Int, mensaje: String) = HttpException(
        Response.error<Any>(codigo, """{"mensaje":"$mensaje"}""".toResponseBody("application/json".toMediaType()))
    )

    // ---------------- ms-equipos ----------------

    @Test fun listarConvierteElJsonDelServidorEnEquipos() = runTest {
        coEvery { equiposApi.listar() } returns listOf(
            EquipoDto(1, "NTB-001", "Notebook", "Lenovo", "EN_MANTENCION")
        )

        val lista = EquipoRemotoRepository(equiposApi).listar()

        assertEquals("NTB-001", lista.single().codigoInterno)
        assertEquals(EstadoEquipo.EN_MANTENCION, lista.single().estado)
    }

    @Test fun crearEnviaLosDatosAlMicroservicio() = runTest {
        coEvery { equiposApi.crear(any()) } returns EquipoDto(7, "NTB-010", "Notebook", "HP", "DISPONIBLE")

        val creado = EquipoRemotoRepository(equiposApi).crear("NTB-010", "Notebook", "HP")

        coVerify { equiposApi.crear(EquipoRequestDto("NTB-010", "Notebook", "HP")) }
        assertEquals(7L, creado.id)
    }

    @Test fun errorDelMicroservicioSeConvierteEnSuMensaje() = runTest {
        coEvery { equiposApi.crear(any()) } throws errorHttp(409, "Ya existe un equipo con el código NTB-001")

        val error = runCatching { EquipoRemotoRepository(equiposApi).crear("NTB-001", "Notebook", "HP") }
            .exceptionOrNull()

        assertEquals("Ya existe un equipo con el código NTB-001", error?.message)
    }

    @Test fun servidorApagadoMuestraMensajeDeConexion() = runTest {
        coEvery { equiposApi.listar() } throws IOException("Connection refused")

        val error = runCatching { EquipoRemotoRepository(equiposApi).listar() }.exceptionOrNull()

        assertTrue(error!!.message!!.startsWith("No se pudo conectar con el microservicio de equipos"))
    }

    // ---------------- ms-reservas ----------------

    @Test fun crearReservaEnviaLasFechasEnFormatoIso() = runTest {
        val inicio = LocalDateTime.of(2030, 5, 6, 8, 0)
        val fin = LocalDateTime.of(2030, 5, 6, 8, 45)
        coEvery { reservasApi.crear(any()) } returns ReservaDto(3, 1, "carlos@colegiomp.cl", "5°A",
            "2030-05-06T08:00:00", "2030-05-06T08:45:00", "RESERVADO")

        val reserva = ReservaRemotaRepository(reservasApi).crear(1, "carlos@colegiomp.cl", "5°A", inicio, fin)

        coVerify { reservasApi.crear(ReservaRequestDto(1, "carlos@colegiomp.cl", "5°A", "2030-05-06T08:00", "2030-05-06T08:45")) }
        assertEquals(inicio, reserva.inicio)
        assertEquals(false, reserva.cancelada)
    }

    // ---------------- API externa de feriados ----------------

    @Test fun buscarDevuelveElFeriadoNacionalDeEsaFecha() = runTest {
        coEvery { feriadosApi.feriadosDeChile(2030) } returns listOf(
            FeriadoDto("2030-12-25", "Navidad", "Christmas Day", true)
        )

        val feriado = FeriadoRepository(feriadosApi).buscar(LocalDate.of(2030, 12, 25))

        assertEquals("Navidad", feriado?.nombre)
    }

    @Test fun diaHabilNoEsFeriado() = runTest {
        coEvery { feriadosApi.feriadosDeChile(2030) } returns listOf(
            FeriadoDto("2030-12-25", "Navidad", "Christmas Day", true)
        )

        assertNull(FeriadoRepository(feriadosApi).buscar(LocalDate.of(2030, 12, 26)))
    }

    @Test fun feriadosRegionalesSeIgnoran() = runTest {
        coEvery { feriadosApi.feriadosDeChile(2030) } returns listOf(
            FeriadoDto("2030-06-07", "Asalto y Toma del Morro de Arica", "Assault and Capture of Cape Arica", false)
        )

        assertNull(FeriadoRepository(feriadosApi).buscar(LocalDate.of(2030, 6, 7)))
    }

    @Test fun losFeriadosDeUnAnioSeConsultanUnaSolaVez() = runTest {
        coEvery { feriadosApi.feriadosDeChile(2030) } returns emptyList()
        val repo = FeriadoRepository(feriadosApi)

        repo.buscar(LocalDate.of(2030, 3, 1))
        repo.buscar(LocalDate.of(2030, 4, 1))

        coVerify(exactly = 1) { feriadosApi.feriadosDeChile(2030) }
    }
}
