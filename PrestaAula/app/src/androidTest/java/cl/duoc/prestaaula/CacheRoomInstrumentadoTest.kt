package cl.duoc.prestaaula

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.prestaaula.data.room.EquipoEntity
import cl.duoc.prestaaula.data.room.HorarioEntity
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.data.room.PrestamoEntity
import cl.duoc.prestaaula.data.room.SesionEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Consultas de la copia local (Room) en un teléfono real/emulador, con base en memoria.
 */
@RunWith(AndroidJUnit4::class)
class CacheRoomInstrumentadoTest {

    private lateinit var db: PrestaAulaDatabase

    @Before fun prepararBase() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(contexto, PrestaAulaDatabase::class.java).build()
    }

    @After fun cerrarBase() {
        db.close()
    }

    private fun prestamo(id: Long, estado: String, inicio: String, fin: String, docente: Long = 2, equipo: Long = 1) =
        PrestamoEntity(id = id, equipoId = equipo, equipoDescripcion = "Notebook Lenovo · NTB-001",
            docenteId = docente, docenteNombre = "Carlos Rojas", curso = "5°A",
            inicio = inicio, fin = fin, estado = estado)

    @Test fun activosEnRangoDetectaChoquesYEquiposSinDevolver() = runBlocking {
        db.prestamos().guardarTodos(listOf(
            prestamo(1, "RESERVADO", "2026-12-14T08:00", "2026-12-14T09:30"),
            prestamo(2, "RESERVADO", "2026-12-14T11:30", "2026-12-14T12:15"),
            prestamo(3, "RETIRADO", "2026-12-10T08:00", "2026-12-10T08:45"),
            prestamo(4, "CANCELADO", "2026-12-14T08:45", "2026-12-14T09:30")
        ))

        val ids = db.prestamos().activosEnRango("2026-12-14T08:45", "2026-12-14T09:30").map { it.id }.toSet()

        assertEquals(setOf(1L, 3L), ids) // choca con 1; el 3 sigue prestado; el 2 no choca; el 4 está cancelado
    }

    @Test fun reemplazarDeDocenteSoloTocaSusPrestamos() = runBlocking {
        db.prestamos().guardarTodos(listOf(
            prestamo(1, "RESERVADO", "2026-12-14T08:00", "2026-12-14T08:45", docente = 2),
            prestamo(2, "RESERVADO", "2026-12-14T08:00", "2026-12-14T08:45", docente = 3)
        ))

        db.prestamos().reemplazarDeDocente(2, listOf(prestamo(1, "CANCELADO", "2026-12-14T08:00", "2026-12-14T08:45")))

        assertEquals("CANCELADO", db.prestamos().obtener(1)?.estado)
        assertEquals("RESERVADO", db.prestamos().obtener(2)?.estado)
    }

    @Test fun reemplazarEquiposQuitaLosEliminadosEnElServidor() = runBlocking {
        db.equipos().guardarTodos(listOf(
            EquipoEntity(1, "NTB-001", "Notebook", "Lenovo", "DISPONIBLE"),
            EquipoEntity(2, "PRY-001", "Proyector", "Epson", "DISPONIBLE")
        ))

        db.equipos().reemplazarTodos(listOf(EquipoEntity(1, "NTB-001", "Notebook", "Lenovo", "PRESTADO")))

        assertEquals(listOf(1L), db.equipos().listar().map { it.id })
        assertEquals("PRESTADO", db.equipos().obtener(1)?.estado)
    }

    @Test fun horarioSeReemplazaCompleto() = runBlocking {
        db.horarios().reemplazar(2, listOf(HorarioEntity(2, 1, 0), HorarioEntity(2, 1, 1)))
        db.horarios().reemplazar(2, listOf(HorarioEntity(2, 3, 4)))

        assertEquals(listOf(HorarioEntity(2, 3, 4)), db.horarios().listar(2))
    }

    @Test fun sesionGuardaLaUltimaPantallaYSeBorraAlSalir() = runBlocking {
        db.sesion().guardar(SesionEntity(usuarioId = 2, nombre = "Carlos Rojas", correo = "carlos@colegiomp.cl", rol = "DOCENTE"))
        db.sesion().guardarRuta("mis_reservas")

        assertEquals("mis_reservas", db.sesion().obtener()?.ultimaRuta)

        db.sesion().borrar()
        assertNull(db.sesion().obtener())
    }
}
