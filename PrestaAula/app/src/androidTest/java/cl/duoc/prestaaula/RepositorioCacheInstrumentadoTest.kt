package cl.duoc.prestaaula

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.repository.Conectividad
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.HorarioRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import cl.duoc.prestaaula.repository.SinConexionException
import cl.duoc.prestaaula.repository.UsuarioRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Repositorios reales + Room real + microservicios falsos.
 * Comprueba el comportamiento "como Facebook": con conexión se descarga y se guarda copia;
 * sin conexión se muestra la copia y no se permite guardar cambios.
 */
@RunWith(AndroidJUnit4::class)
class RepositorioCacheInstrumentadoTest {

    private lateinit var db: PrestaAulaDatabase
    private val usuariosApi = UsuariosApiFalsa()
    private val equiposApi = EquiposApiFalsa()
    private val prestamosApi = PrestamosApiFalsa()
    private lateinit var usuarios: UsuarioRepository
    private lateinit var equipos: EquipoRepository
    private lateinit var prestamos: PrestamoRepository
    private lateinit var horarios: HorarioRepository

    private val lunes = LocalDate.now().plusWeeks(1).with(java.time.DayOfWeek.MONDAY)
    private val inicio = LocalDateTime.of(lunes, LocalTime.of(8, 0))
    private val fin = LocalDateTime.of(lunes, LocalTime.of(9, 30))

    @Before fun preparar() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(contexto, PrestaAulaDatabase::class.java).build()
        usuarios = UsuarioRepository(usuariosApi, db.usuarios(), db.sesion())
        equipos = EquipoRepository(equiposApi, prestamosApi, db.equipos())
        prestamos = PrestamoRepository(prestamosApi, db.prestamos(), equipos) { "Zm90bw==" }
        horarios = HorarioRepository(usuariosApi, db.horarios())
        Conectividad.marcarEnLinea()
    }

    @After fun cerrar() {
        db.close()
        Conectividad.marcarEnLinea()
    }

    @Test fun sinConexionSeMuestraElUltimoInventarioDescargado() = runBlocking {
        assertEquals(2, equipos.listar().size)

        equiposApi.sinConexion = true
        val copia = equipos.listar()

        assertEquals(listOf("NTB-001", "PRY-001"), copia.map { it.codigoInterno }.sorted())
        assertFalse(Conectividad.enLinea.value)
    }

    @Test fun alVolverLaConexionSeVuelveAMostrarEnLinea() = runBlocking {
        equiposApi.sinConexion = true
        equipos.listar()
        equiposApi.sinConexion = false
        equipos.listar()

        assertTrue(Conectividad.enLinea.value)
    }

    @Test fun equipoEliminadoEnOtroTelefonoDesapareceDeLaCopia() = runBlocking {
        equipos.listar()
        equiposApi.equipos.removeAll { it.id == 2L }

        assertEquals(listOf(1L), equipos.listar().map { it.id })
    }

    @Test fun guardarSinConexionNoModificaNada() = runBlocking {
        equipos.listar()
        equiposApi.sinConexion = true

        val error = runCatching { equipos.insertar(Equipo(codigoInterno = "TAB-009", tipo = "Tablet", marca = "Samsung")) }
            .exceptionOrNull()

        assertTrue(error is SinConexionException)
        assertEquals(2, db.equipos().listar().size)
    }

    @Test fun elMensajeDelMicroservicioLlegaALaPantalla() = runBlocking {
        val error = runCatching { equipos.insertar(Equipo(codigoInterno = "NTB-001", tipo = "Notebook", marca = "HP")) }
            .exceptionOrNull()

        assertEquals("Ya existe un equipo con el código NTB-001", error?.message)
    }

    @Test fun misReservasSeVenSinConexion() = runBlocking {
        prestamos.crearReserva(1, 2, "5°A", inicio, fin)
        prestamosApi.sinConexion = true

        val copia = prestamos.listarPorDocente(2)

        assertEquals(1, copia.size)
        assertEquals("Carlos Rojas", copia.single().docenteNombre)
        assertEquals(inicio, copia.single().prestamo.inicio)
    }

    @Test fun reservaDevueltaEnOtroTelefonoSaleDeLosActivos() = runBlocking {
        val id = prestamos.crearReserva(1, 2, "5°A", inicio, fin)
        assertEquals(1, prestamos.listarActivos().size)

        val i = prestamosApi.prestamos.indexOfFirst { it.id == id }
        prestamosApi.prestamos[i] = prestamosApi.prestamos[i].copy(estado = "DEVUELTO")

        assertTrue(prestamos.listarActivos().isEmpty())
    }

    @Test fun devolucionEnviaLaFotoYMarcaQueTieneFoto() = runBlocking {
        val id = prestamos.crearReserva(1, 2, "5°A", inicio, fin)
        prestamos.registrarRetiro(id)
        prestamos.confirmarRetiroDocente(id, 2)
        prestamos.confirmarDevolucionDocente(id, 2)

        prestamos.registrarDevolucion(id, cl.duoc.prestaaula.model.EstadoDevolucion.BUEN_ESTADO, "", "/ruta/foto.jpg")

        val detalle = prestamos.obtenerDetalle(id)!!.prestamo
        assertEquals(EstadoPrestamo.DEVUELTO, detalle.estado)
        assertTrue(detalle.tieneFoto)
    }

    @Test fun mantencionCancelaLasReservasPendientes() = runBlocking {
        val id = prestamos.crearReserva(1, 2, "5°A", inicio, fin)

        equipos.cambiarEstado(1, cl.duoc.prestaaula.model.EstadoEquipo.EN_MANTENCION)

        assertEquals("CANCELADO", prestamosApi.prestamos.first { it.id == id }.estado)
    }

    @Test fun loginGuardaLaSesionYLaPantalla() = runBlocking {
        val u = usuarios.login(" Carlos@ColegioMP.cl ", "1234")!!
        usuarios.guardarRuta("mis_reservas")

        val sesion = usuarios.sesionGuardada()!!
        assertEquals(u, sesion.usuario)
        assertEquals("mis_reservas", sesion.ultimaRuta)

        usuarios.cerrarSesion()
        assertNull(usuarios.sesionGuardada())
    }

    @Test fun claveIncorrectaNoAbreSesion() = runBlocking {
        assertNull(usuarios.login("carlos@colegiomp.cl", "0000"))
        assertNull(usuarios.sesionGuardada())
    }

    @Test fun horarioGuardadoSeVeSinConexion() = runBlocking {
        horarios.guardarDia(2, 1, setOf(0, 1))
        usuariosApi.sinConexion = true

        assertEquals(mapOf(1 to setOf(0, 1)), horarios.listar(2))
    }
}
