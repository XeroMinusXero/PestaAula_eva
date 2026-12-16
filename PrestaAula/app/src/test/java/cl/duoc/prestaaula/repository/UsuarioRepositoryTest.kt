package cl.duoc.prestaaula.repository

import cl.duoc.prestaaula.data.remote.BloqueDto
import cl.duoc.prestaaula.data.remote.HorarioDiaBody
import cl.duoc.prestaaula.data.remote.LoginBody
import cl.duoc.prestaaula.data.remote.UsuarioDto
import cl.duoc.prestaaula.data.remote.UsuariosApi
import cl.duoc.prestaaula.data.room.HorarioDao
import cl.duoc.prestaaula.data.room.HorarioEntity
import cl.duoc.prestaaula.data.room.SesionDao
import cl.duoc.prestaaula.data.room.SesionEntity
import cl.duoc.prestaaula.data.room.UsuarioDao
import cl.duoc.prestaaula.errorHttp
import cl.duoc.prestaaula.model.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

/** Login y horario: ms-usuarios simulado con MockK, Room simulado con MockK. */
class UsuarioRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val usuariosDao = mockk<UsuarioDao>(relaxUnitFun = true)
    private val sesionDao = mockk<SesionDao>(relaxUnitFun = true)
    private val horarioDao = mockk<HorarioDao>(relaxUnitFun = true)
    private val usuarios = UsuarioRepository(api, usuariosDao, sesionDao)
    private val horarios = HorarioRepository(api, horarioDao)

    private val carlos = UsuarioDto(2, "Carlos Rojas", "carlos@colegiomp.cl", "DOCENTE")

    @AfterEach fun reiniciarConectividad() = Conectividad.marcarEnLinea()

    @Test fun loginNormalizaElCorreoYGuardaLaSesion() = runTest {
        coEvery { api.login(LoginBody("carlos@colegiomp.cl", "1234")) } returns carlos

        val u = usuarios.login("  Carlos@ColegioMP.cl ", "1234")

        assertEquals(Rol.DOCENTE, u?.rol)
        coVerify { sesionDao.guardar(match { it.usuarioId == 2L && it.ultimaRuta == null }) }
    }

    @Test fun claveIncorrecta401DevuelveNullSinGuardarSesion() = runTest {
        coEvery { api.login(any()) } throws errorHttp(401, "Correo o clave incorrectos")

        assertNull(usuarios.login("carlos@colegiomp.cl", "0000"))
        coVerify(exactly = 0) { sesionDao.guardar(any()) }
    }

    @Test fun loginSinConexionAvisaQueSeNecesitaConexion() = runTest {
        coEvery { api.login(any()) } throws IOException("failed to connect")

        val error = runCatching { usuarios.login("carlos@colegiomp.cl", "1234") }.exceptionOrNull()

        assertTrue(error is SinConexionException)
    }

    @Test fun sesionGuardadaRecuperaUsuarioYPantalla() = runTest {
        coEvery { sesionDao.obtener() } returns SesionEntity(usuarioId = 2, nombre = "Carlos Rojas",
            correo = "carlos@colegiomp.cl", rol = "DOCENTE", ultimaRuta = "mis_reservas")

        val s = usuarios.sesionGuardada()

        assertEquals(2L, s?.usuario?.id)
        assertEquals("mis_reservas", s?.ultimaRuta)
    }

    @Test fun sesionConRolDesconocidoSeIgnora() = runTest {
        coEvery { sesionDao.obtener() } returns SesionEntity(usuarioId = 2, nombre = "X", correo = "x@x.cl", rol = "OTRO")

        assertNull(usuarios.sesionGuardada())
    }

    @Test fun horarioSinConexionUsaLaCopia() = runTest {
        coEvery { api.horario(2) } throws IOException("timeout")
        coEvery { horarioDao.listar(2) } returns listOf(HorarioEntity(2, 1, 0), HorarioEntity(2, 1, 1))

        assertEquals(mapOf(1 to setOf(0, 1)), horarios.listar(2))
    }

    @Test fun guardarDiaEnviaBloquesOrdenadosYActualizaLaCopia() = runTest {
        coEvery { api.guardarDia(2, 3, HorarioDiaBody(listOf(1, 4))) } returns listOf(BloqueDto(3, 1), BloqueDto(3, 4))

        horarios.guardarDia(2, 3, setOf(4, 1))

        coVerify { horarioDao.reemplazar(2, listOf(HorarioEntity(2, 3, 1), HorarioEntity(2, 3, 4))) }
    }

    @Test fun bloqueInvalidoNoLlegaAlServidor() = runTest {
        val error = runCatching { horarios.guardarDia(2, 1, setOf(20)) }.exceptionOrNull()

        assertEquals("Bloque inválido", error?.message)
        coVerify(exactly = 0) { api.guardarDia(any(), any(), any()) }
    }
}
