package cl.duoc.prestaaula.viewmodel

import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.repository.UsuarioRepository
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
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Casos de AuthViewModel que complementan FormulariosViewModelTest:
 * estado "cargando" mientras responde la base, credenciales incorrectas y cierre de sesión.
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
        assertEquals(AuthUi(), vm.ui.value)
    }
}
