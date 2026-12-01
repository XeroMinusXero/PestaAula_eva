package cl.duoc.prestaaula

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.data.room.UsuarioEntity
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.ChoqueDeHorarioException
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.HorarioRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class FlujoReservaInstrumentadoTest {
    private lateinit var db: PrestaAulaDatabase
    private lateinit var prestamos: PrestamoRepository
    private lateinit var equipos: EquipoRepository
    private lateinit var horarios: HorarioRepository
    private var docenteId = 0L
    private var equipoId = 0L
    private val equipo = Equipo(codigoInterno = "EQ-1", tipo = "Notebook", marca = "Prueba")
    private val fecha = LocalDate.now().plusDays(2)
    private val bloque = BloquesHorarios.todos.first()
    private val desde = LocalDateTime.of(fecha, bloque.inicio)
    private val hasta = LocalDateTime.of(fecha, bloque.fin)

    @Before
    fun prepararBase() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(contexto, PrestaAulaDatabase::class.java).build()
        prestamos = PrestamoRepository(db)
        equipos = EquipoRepository(db)
        horarios = HorarioRepository(db)
        runBlocking {
            docenteId = crearUsuario("titular@example.com", "DOCENTE")
            equipoId = equipos.insertar(equipo)
        }
    }

    @After
    fun cerrarBase() {
        db.close()
    }

    @Test
    fun reservaRespetaHorarioDelDocenteYEvitaChoques() = runBlocking {
        val sinHorario = runCatching { crearReserva() }.exceptionOrNull()
        assertTrue(sinHorario is IllegalArgumentException)
        assertTrue(sinHorario?.message.orEmpty().contains("disponibilidad docente"))
        asignarBloque()
        val id = crearReserva()
        assertTrue(id > 0)

        val choque = runCatching { crearReserva() }.exceptionOrNull()
        assertTrue(choque is ChoqueDeHorarioException)
        prestamos.cancelar(id, docenteId)
        val historial = prestamos.listarPorDocente(docenteId)
        assertEquals(id, historial.single().prestamo.id)
        assertEquals(EstadoPrestamo.CANCELADO, historial.single().prestamo.estado)
    }

    @Test
    fun reservaConInicioFueraDelBloqueEsRechazada() = runBlocking {
        asignarBloque()
        val error = runCatching {
            prestamos.crearReserva(equipoId, docenteId, "5A", desde.plusMinutes(1), hasta)
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals("Usa bloques escolares válidos", error?.message)
        assertTrue(prestamos.listarPorDocente(docenteId).isEmpty())
    }

    @Test
    fun soloUnDocentePuedeCrearReservas() = runBlocking {
        val cra = crearUsuario("cra@example.com", "ENCARGADO_CRA")
        val error = runCatching {
            prestamos.crearReserva(equipoId, cra, "5A", desde, hasta)
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals("Solo los docentes pueden reservar", error?.message)
    }

    @Test
    fun codigoDeEquipoDuplicadoEsRechazadoPorRepositorio() = runBlocking {
        val error = runCatching { equipos.insertar(equipo) }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals("Ya existe un equipo con el código EQ-1", error?.message)
        assertEquals(1, equipos.listar().size)
    }

    @Test
    fun retiroCambiaEquipoAPrestadoYRechazaRepeticion() = runBlocking {
        asignarBloque()
        val id = crearReserva()
        assertEquals(EstadoEquipo.DISPONIBLE, equipos.obtener(equipoId)?.estado)

        prestamos.registrarRetiro(id)

        assertEquals(EstadoEquipo.PRESTADO, equipos.obtener(equipoId)?.estado)
        assertEquals(EstadoPrestamo.RETIRADO, prestamos.obtenerDetalle(id)?.prestamo?.estado)
        val repetido = runCatching { prestamos.registrarRetiro(id) }.exceptionOrNull()
        assertTrue(repetido is IllegalStateException)
    }

    @Test
    fun devolucionEnBuenEstadoDejaEquipoDisponible() = runBlocking {
        val id = retirarEquipo()
        prestamos.confirmarRetiroDocente(id, docenteId)
        prestamos.confirmarDevolucionDocente(id, docenteId)

        prestamos.registrarDevolucion(id, EstadoDevolucion.BUEN_ESTADO, "", null)

        assertEquals(EstadoEquipo.DISPONIBLE, equipos.obtener(equipoId)?.estado)
        val prestamo = prestamos.obtenerDetalle(id)?.prestamo
        assertEquals(EstadoPrestamo.DEVUELTO, prestamo?.estado)
        assertEquals(EstadoDevolucion.BUEN_ESTADO, prestamo?.estadoDevolucion)
    }

    @Test
    fun devolucionConDanoExigeDetalleYCambiaEstadoAMantencion() = runBlocking {
        val id = retirarEquipo()
        prestamos.confirmarRetiroDocente(id, docenteId)
        prestamos.confirmarDevolucionDocente(id, docenteId)

        val error = runCatching {
            prestamos.registrarDevolucion(id, EstadoDevolucion.DANADO, "Mal", null)
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertEquals(EstadoEquipo.PRESTADO, equipos.obtener(equipoId)?.estado)
        assertEquals(EstadoPrestamo.RETIRADO, prestamos.obtenerDetalle(id)?.prestamo?.estado)

        prestamos.registrarDevolucion(id, EstadoDevolucion.DANADO, "Pantalla rota", null)

        assertEquals(EstadoEquipo.EN_MANTENCION, equipos.obtener(equipoId)?.estado)
        val prestamo = prestamos.obtenerDetalle(id)?.prestamo
        assertEquals(EstadoPrestamo.DEVUELTO, prestamo?.estado)
        assertEquals("Pantalla rota", prestamo?.observaciones)
    }

    @Test
    fun confirmacionesExigenTitularYElOrdenDeRetiroYDevolucion() = runBlocking {
        val id = retirarEquipo()
        val otroDocente = crearUsuario("otro@example.com", "DOCENTE")

        assertTrue(runCatching { prestamos.confirmarRetiroDocente(id, otroDocente) }
            .exceptionOrNull() is IllegalStateException)
        assertTrue(runCatching { prestamos.confirmarDevolucionDocente(id, docenteId) }
            .exceptionOrNull() is IllegalStateException)
        prestamos.confirmarRetiroDocente(id, docenteId)
        assertTrue(runCatching { prestamos.confirmarDevolucionDocente(id, otroDocente) }
            .exceptionOrNull() is IllegalStateException)

        val error = runCatching {
            prestamos.registrarDevolucion(id, EstadoDevolucion.BUEN_ESTADO, "", null)
        }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
        assertEquals("El docente debe confirmar la devolución antes de recibirla", error?.message)
        assertEquals(EstadoEquipo.PRESTADO, equipos.obtener(equipoId)?.estado)
        prestamos.confirmarDevolucionDocente(id, docenteId)
        assertNotNull(prestamos.obtenerDetalle(id)?.prestamo?.confirmacionDevolucionDocente)
    }

    private suspend fun crearUsuario(correo: String, rol: String) =
        db.usuarios().insertar(UsuarioEntity(nombre = "Usuario de prueba", correo = correo,
            clave = "sin-login", rol = rol))

    private suspend fun asignarBloque() = horarios.guardarDia(docenteId, fecha.dayOfWeek.value, setOf(0))

    private suspend fun crearReserva() = prestamos.crearReserva(equipoId, docenteId, "5A", desde, hasta)

    private suspend fun retirarEquipo(): Long {
        asignarBloque()
        val id = crearReserva()
        prestamos.registrarRetiro(id)
        return id
    }
}
