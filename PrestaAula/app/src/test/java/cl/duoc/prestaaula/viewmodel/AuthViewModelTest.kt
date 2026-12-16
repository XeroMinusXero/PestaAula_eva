package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.repository.SesionGuardada
import cl.duoc.prestaaula.repository.SinConexionException
import cl.duoc.prestaaula.repository.UsuarioRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Casos de AuthViewModel que complementan FormulariosViewModelTest:
 * estado "cargando" mientras responde ms-usuarios, credenciales incorrectas, cierre de sesión
 * y restauración de la sesión guardada en Room (la app reabre donde quedó).
 *
 * - MockK simula UsuarioRepository (así no se necesita Room ni Android).
 * - kotlinx-coroutines-test reemplaza Dispatchers.Main, que usa viewModelScope,
 *   y permite avanzar las corrutinas con runCurrent() / advanceUntilIdle().
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val repo = mockk<UsuarioRepository>()
    private lateinit var vm: AuthViewModel

    private val carlos = Usuario(2, "Carlos Rojas", "carlos@colegiomp.cl", Rol.DOCENTE)

    @BeforeEach fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { repo.sesionGuardada() } returns null
        coEvery { repo.cerrarSesion() } just Runs
        coEvery { repo.guardarRuta(any()) } just Runs
        vm = AuthViewModel(repo)
    }

    @AfterEach fun tearDown() {
        Dispatchers.resetMain()
    }






    @Test fun loginCorrectoActualizaElStateFlowConElUsuario() = runTest {
        coEvery { repo.login("carlos@colegiomp.cl", "1234") } coAnswers {
            delay(500) // simula la demora de la base de datos
            carlos
        }
        vm.onCorreo("carlos@colegiomp.cl")
        vm.onClave("1234")
        vm.iniciarSesion()

        runCurrent() // la corrutina empezó, pero el repositorio aún no responde
        assertTrue(vm.ui.value.cargando)

        advanceUntilIdle() // termina la corrutina
        assertFalse(vm.ui.value.cargando)
        assertEquals(carlos, vm.ui.value.usuario)
        assertNull(vm.ui.value.error)
    }

    @Test fun credencialesIncorrectasMuestranError() = runTest {
        coEvery { repo.login(any(), any()) } returns null
        vm.onCorreo("carlos@colegiomp.cl")
        vm.onClave("clave-mala")
        vm.iniciarSesion()
        advanceUntilIdle()

        assertEquals("Correo o clave incorrectos", vm.ui.value.error)
        assertNull(vm.ui.value.usuario)
        assertFalse(vm.ui.value.cargando)
    }


    @Test fun cerrarSesionVuelveAlEstadoInicial() = runTest {
        coEvery { repo.login(any(), any()) } returns carlos
        vm.onCorreo("carlos@colegiomp.cl")
        vm.onClave("1234")
        vm.iniciarSesion()
        advanceUntilIdle()

        vm.cerrarSesion()
        advanceUntilIdle()
        assertEquals(AuthUi(restaurando = false), vm.ui.value)
        coVerify { repo.cerrarSesion() } // también se borra la sesión guardada en Room
    }

    @Test fun alAbrirLaAppSeRestauraLaSesionGuardada() = runTest {
        coEvery { repo.sesionGuardada() } returns SesionGuardada(carlos, "mis_reservas")
        val restaurado = AuthViewModel(repo)
        assertTrue(restaurado.ui.value.restaurando)

        advanceUntilIdle()

        assertFalse(restaurado.ui.value.restaurando)
        assertEquals(carlos, restaurado.ui.value.usuario)
        assertEquals("mis_reservas", restaurado.ui.value.rutaPendiente)
    }

    @Test fun sinSesionGuardadaQuedaEnElLogin() = runTest {
        advanceUntilIdle()

        assertFalse(vm.ui.value.restaurando)
        assertNull(vm.ui.value.usuario)
    }

    @Test fun recordarPantallaSoloConSesionAbierta() = runTest {
        advanceUntilIdle()
        vm.recordarPantalla("inventario")
        advanceUntilIdle()
        coVerify(exactly = 0) { repo.guardarRuta(any()) }

        coEvery { repo.login(any(), any()) } returns carlos
        vm.onCorreo("carlos@colegiomp.cl")
        vm.onClave("1234")
        vm.iniciarSesion()
        advanceUntilIdle()
        vm.recordarPantalla("mis_reservas")
        advanceUntilIdle()

        coVerify { repo.guardarRuta("mis_reservas") }
    }

    @Test fun sinConexionElLoginMuestraElAviso() = runTest {
        coEvery { repo.login(any(), any()) } throws SinConexionException("iniciar sesión")
        vm.onCorreo("carlos@colegiomp.cl")
        vm.onClave("1234")
        vm.iniciarSesion()
        advanceUntilIdle()

        assertTrue(vm.ui.value.error!!.startsWith("Sin conexión con el servidor del colegio"))
    }
}
