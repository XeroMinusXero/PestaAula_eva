package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.DevolucionBody
import cl.duoc.prestaaula.data.remote.PrestamoDto
import cl.duoc.prestaaula.data.remote.PrestamosApi
import cl.duoc.prestaaula.data.remote.ReservaBody
import cl.duoc.prestaaula.data.room.PrestamoDao
import cl.duoc.prestaaula.data.room.PrestamoEntity
import cl.duoc.prestaaula.errorHttp
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoPrestamo
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * PrestamoRepository con el microservicio (PrestamosApi) y Room (PrestamoDao) simulados:
 * - con conexión: envía al servidor y guarda la respuesta en la copia local;
 * - sin conexión: las lecturas usan la copia y las escrituras se rechazan.
 */
class PrestamoRepositoryTest {

    private val api = mockk<PrestamosApi>()
    private val dao = mockk<PrestamoDao>(relaxUnitFun = true)
    private val repo = PrestamoRepository(api, dao, mockk()) { ruta -> "base64-de-$ruta" }

    private val dia = LocalDate.now().plusDays(3)
    private val inicio = LocalDateTime.of(dia, LocalTime.of(8, 0))
    private val fin = LocalDateTime.of(dia, LocalTime.of(9, 30))

    private val dto = PrestamoDto(
        id = 10, equipoId = 1, equipoDescripcion = "Notebook Lenovo · NTB-001", equipoTipo = "Notebook",
        docenteId = 2, docenteNombre = "Carlos Rojas", curso = "5°A",
        inicio = "${dia}T08:00:00", fin = "${dia}T09:30:00", estado = "RESERVADO",
        retiro = "${dia}T08:03:27.123"
    )
    private val entidad = PrestamoEntity(
        id = 10, equipoId = 1, equipoDescripcion = "Notebook Lenovo · NTB-001", equipoTipo = "Notebook",
        docenteId = 2, docenteNombre = "Carlos Rojas", curso = "5°A",
        inicio = "${dia}T08:00", fin = "${dia}T09:30", estado = "RESERVADO"
    )

    @AfterEach fun reiniciarConectividad() = Conectividad.marcarEnLinea()

    @Test fun reservaEnviaFechasIsoYGuardaLaCopia() = runTest {
        val cuerpo = slot<ReservaBody>()
        coEvery { api.reservar(capture(cuerpo)) } returns dto

        val id = repo.crearReserva(1, 2, " 5°A ", inicio, fin)

        assertEquals(10L, id)
        assertEquals("${dia}T08:00:00", cuerpo.captured.inicio)
        assertEquals("5°A", cuerpo.captured.curso)
        coVerify { dao.guardar(match { it.id == 10L && it.inicio == "${dia}T08:00" && it.retiro == "${dia}T08:03" }) }
    }

    @Test fun reglaRotaEnElServidorMuestraSuMensaje() = runTest {
        coEvery { api.reservar(any()) } throws errorHttp(409, "El equipo ya está reservado o permanece prestado")

        val error = runCatching { repo.crearReserva(1, 2, "5°A", inicio, fin) }.exceptionOrNull()

        assertEquals("El equipo ya está reservado o permanece prestado", error?.message)
        coVerify(exactly = 0) { dao.guardar(any()) }
    }

    @Test fun reservarSinConexionLanzaSinConexion() = runTest {
        coEvery { api.reservar(any()) } throws IOException("failed to connect")

        val error = runCatching { repo.crearReserva(1, 2, "5°A", inicio, fin) }.exceptionOrNull()

        assertTrue(error is SinConexionException)
        assertFalse(Conectividad.enLinea.value)
    }

    @Test fun misReservasConConexionReemplazanLaCopiaDelDocente() = runTest {
        coEvery { api.listar(docenteId = 2) } returns listOf(dto)
        coEvery { dao.porDocente(2) } returns listOf(entidad)

        val lista = repo.listarPorDocente(2)

        coVerify { dao.reemplazarDeDocente(2, any()) }
        assertEquals("Carlos Rojas", lista.single().docenteNombre)
        assertEquals(inicio, lista.single().prestamo.inicio)
        assertTrue(Conectividad.enLinea.value)
    }

    @Test fun misReservasSinConexionMuestranLaCopia() = runTest {
        coEvery { api.listar(docenteId = 2) } throws IOException("failed to connect")
        coEvery { dao.porDocente(2) } returns listOf(entidad)

        val lista = repo.listarPorDocente(2)

        assertEquals(1, lista.size)
        assertEquals(EstadoPrestamo.RESERVADO, lista.single().prestamo.estado)
        assertFalse(Conectividad.enLinea.value)
        coVerify(exactly = 0) { dao.reemplazarDeDocente(any(), any()) }
    }

    @Test fun servidorCaido503TambienMuestraLaCopia() = runTest {
        coEvery { api.listar(activos = true) } throws errorHttp(503, "El servicio de equipos no responde")
        coEvery { dao.listarActivos() } returns listOf(entidad)

        assertEquals(1, repo.listarActivos().size)
        assertFalse(Conectividad.enLinea.value)
    }

    @Test fun devolucionDanadaSinDescripcionNoLlegaAlServidor() = runTest {
        val error = runCatching {
            repo.registrarDevolucion(10, EstadoDevolucion.DANADO, "mal", null)
        }.exceptionOrNull()

        assertEquals("Describe la incidencia (mínimo 5 caracteres)", error?.message)
        coVerify(exactly = 0) { api.devolver(any(), any()) }
    }

    @Test fun devolucionEnviaLaFotoEnBase64() = runTest {
        val cuerpo = slot<DevolucionBody>()
        coEvery { api.devolver(10, capture(cuerpo)) } returns dto.copy(estado = "DEVUELTO", tieneFoto = true)

        repo.registrarDevolucion(10, EstadoDevolucion.CON_DETALLES, " Tecla suelta ", "/fotos/f.jpg")

        assertEquals("base64-de-/fotos/f.jpg", cuerpo.captured.fotoBase64)
        assertEquals("CON_DETALLES", cuerpo.captured.estadoDevolucion)
        assertEquals("Tecla suelta", cuerpo.captured.observaciones)
        coVerify { dao.guardar(match { it.estado == "DEVUELTO" && it.tieneFoto }) }
    }

    @Test fun entregarGuardaElNuevoEstado() = runTest {
        coEvery { api.entregar(10) } returns dto.copy(estado = "RETIRADO")

        repo.registrarRetiro(10)

        coVerify { dao.guardar(match { it.estado == "RETIRADO" }) }
    }
}
