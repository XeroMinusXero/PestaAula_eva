package cl.duoc.prestaaula

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.data.room.UsuarioEntity
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.ChoqueDeHorarioException
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.EquipoNoDisponibleException
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.HorarioRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Casos de Room que complementan FlujoReservaInstrumentadoTest:
 * solapamientos parciales, bloques consecutivos, equipo en mantención,
 * cancelación de reservas al dañarse un equipo y cambios de estado manuales.
 *
 * Base Room EN MEMORIA: se crea vacía en cada prueba y no toca los datos de la app.
 * Herramientas: JUnit 4 (runner AndroidJUnit4) y runBlocking para las funciones suspend.
 */
@RunWith(AndroidJUnit4::class)
class PrestamoRepositoryInstrumentadoTest {

    private lateinit var db: PrestaAulaDatabase
    private lateinit var prestamos: PrestamoRepository
    private lateinit var equipos: EquipoRepository
    private lateinit var horarios: HorarioRepository
    private var docenteId = 0L
    private var equipoId = 0L

    // Dentro de una semana: siempre es una fecha futura.
    private val fecha = LocalDate.now().plusDays(7)

    @Before fun prepararBase() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(contexto, PrestaAulaDatabase::class.java).build()
        prestamos = PrestamoRepository(db)
        equipos = EquipoRepository(db)
        horarios = HorarioRepository(db)
        runBlocking {
            docenteId = db.usuarios().insertar(UsuarioEntity(nombre = "Docente Prueba",
                correo = "docente@test.cl", clave = "no-se-usa", rol = "DOCENTE"))
            // Bloques 1 al 4 (índices 0..3) asignados el día de la prueba.
            horarios.guardarDia(docenteId, fecha.dayOfWeek.value, setOf(0, 1, 2, 3))
            equipoId = equipos.insertar(Equipo(codigoInterno = "NTB-TEST", tipo = "Notebook", marca = "Prueba"))
        }
    }

    @After fun cerrarBase() {
        db.close()
    }

    private fun inicioBloque(i: Int) = LocalDateTime.of(fecha, BloquesHorarios.todos[i].inicio)
    private fun finBloque(i: Int) = LocalDateTime.of(fecha, BloquesHorarios.todos[i].fin)
    private suspend fun estadoEquipo() = equipos.obtener(equipoId)!!.estado
    private suspend fun estadoPrestamo(id: Long) = prestamos.obtenerDetalle(id)!!.prestamo.estado

    private suspend fun reservar(desde: Int, hasta: Int, curso: String = "5°A") =
        prestamos.crearReserva(equipoId, docenteId, curso, inicioBloque(desde), finBloque(hasta))

    /** Reserva el bloque 1, la entrega y deja confirmados retiro y devolución por el docente. */
    private suspend fun prestamoListoParaDevolver(): Long {
        val id = reservar(0, 0)
        prestamos.registrarRetiro(id)
        prestamos.confirmarRetiroDocente(id, docenteId)
        prestamos.confirmarDevolucionDocente(id, docenteId)
        return id
    }

    // ---------------- Reservas ----------------

    @Test fun reservasParcialmenteSuperpuestasGeneranConflicto() = runBlocking {
        reservar(0, 1) // 08:00-09:30
        val error = runCatching { reservar(1, 2, "6°B") }.exceptionOrNull() // 08:45-10:30
        assertTrue(error is ChoqueDeHorarioException)
    }

    @Test fun reservasEnHorariosDistintosNoGeneranConflicto() = runBlocking {
        val primera = reservar(0, 0)
        val segunda = reservar(3, 3, "6°B")
        assertTrue(primera > 0 && segunda > 0)
    }

    @Test fun reservaQueTerminaCuandoComienzaOtraNoSeSuperpone() = runBlocking {
        reservar(0, 0)                     // termina 08:45
        val segunda = reservar(1, 1, "6°B") // comienza 08:45
        assertTrue(segunda > 0)
    }

    @Test fun bloqueNoAsignadoAlDocenteEsRechazado() = runBlocking {
        val error = runCatching { reservar(5, 5) }.exceptionOrNull() // bloque 6, no asignado
        assertTrue(error is IllegalArgumentException)
        assertTrue(error!!.message!!.contains("disponibilidad docente"))
    }

    @Test fun equipoEnMantencionNoSePuedeReservar() = runBlocking {
        equipos.cambiarEstado(equipoId, EstadoEquipo.EN_MANTENCION)
        val error = runCatching { reservar(0, 0) }.exceptionOrNull()
        assertTrue(error is EquipoNoDisponibleException)
    }

    // ---------------- Devoluciones ----------------

    @Test fun devolucionConDanoCancelaLasReservasPendientesDelEquipo() = runBlocking {
        val reservaPosterior = reservar(3, 3, "6°B") // hecha antes de la entrega
        val id = prestamoListoParaDevolver()

        prestamos.registrarDevolucion(id, EstadoDevolucion.DANADO, "Pantalla trizada", null)

        assertEquals(EstadoEquipo.EN_MANTENCION, estadoEquipo())
        assertEquals(EstadoPrestamo.CANCELADO, estadoPrestamo(reservaPosterior))
    }

    @Test fun devolucionConDetallesTambienPasaAMantencion() = runBlocking {
        val id = prestamoListoParaDevolver()
        prestamos.registrarDevolucion(id, EstadoDevolucion.CON_DETALLES, "Falta el cargador", null)
        assertEquals(EstadoEquipo.EN_MANTENCION, estadoEquipo())
    }

    // ---------------- Cambios de estado manuales ----------------

    @Test fun equipoPrestadoNoPuedeCambiarseDeEstadoManualmente() = runBlocking {
        prestamos.registrarRetiro(reservar(0, 0))
        val error = runCatching { equipos.cambiarEstado(equipoId, EstadoEquipo.EN_MANTENCION) }.exceptionOrNull()
        assertEquals("No puedes modificar un equipo prestado", error?.message)
    }

    @Test fun estadoPrestadoSoloSeObtieneConUnaEntrega() = runBlocking {
        val error = runCatching { equipos.cambiarEstado(equipoId, EstadoEquipo.PRESTADO) }.exceptionOrNull()
        assertEquals("El estado PRESTADO solo se obtiene con una entrega", error?.message)
    }
}
