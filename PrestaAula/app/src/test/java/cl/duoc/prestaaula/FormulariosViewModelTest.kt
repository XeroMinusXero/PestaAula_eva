package cl.duoc.prestaaula

import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.UsuarioRepository
import cl.duoc.prestaaula.viewmodel.AuthUi
import cl.duoc.prestaaula.viewmodel.AuthViewModel
import cl.duoc.prestaaula.viewmodel.EquipoFormViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FormulariosViewModelTest {
    private val usuarios = mockk<UsuarioRepository>()
    private val equipos = mockk<EquipoRepository>()
    // Se crea después de Dispatchers.setMain: al nacer, AuthViewModel lee la sesión guardada.
    private lateinit var auth: AuthViewModel
    private val formulario = EquipoFormViewModel(equipos)
    private val correo = "docente@example.com"

    @BeforeEach
    fun prepararCorrutinas() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { usuarios.sesionGuardada() } returns null
        auth = AuthViewModel(usuarios)
    }

    @AfterEach
    fun restaurarCorrutinas() {
        Dispatchers.resetMain()
    }

    @Test
    fun loginParteSinCredencialesNiSesion() {
        assertEquals(AuthUi(), auth.ui.value)
    }

    @Test
    fun correoVacioOInvalidoMuestraError() = runTest {
        auth.onClave("1234")
        for (valor in listOf("", "docente@", "docente example.com")) {
            auth.onCorreo(valor)
            auth.iniciarSesion()
            assertEquals("Ingresa un correo válido", auth.ui.value.error)
        }
        advanceUntilIdle()
        coVerify(exactly = 0) { usuarios.login(any(), any()) }
    }

    @Test
    fun claveEnBlancoMuestraError() = runTest {
        auth.onCorreo(correo)
        auth.onClave("  ")
        auth.iniciarSesion()
        advanceUntilIdle()

        assertEquals("Ingresa tu clave", auth.ui.value.error)
        coVerify(exactly = 0) { usuarios.login(any(), any()) }
    }

    @Test
    fun loginExitosoPublicaUsuario() = runTest {
        val usuario = Usuario(1, "Docente de prueba", correo, Rol.DOCENTE)
        coEvery { usuarios.login(correo, "1234") } returns usuario
        auth.onCorreo(correo)
        auth.onClave("1234")
        auth.iniciarSesion()
        advanceUntilIdle()

        assertEquals(usuario, auth.ui.value.usuario)
        assertFalse(auth.ui.value.cargando)
        assertNull(auth.ui.value.error)
    }

    @Test
    fun errorDelRepositorioDeLoginSeReflejaEnElEstado() = runTest {
        coEvery { usuarios.login(correo, "1234") } throws IllegalStateException("Error de lectura")
        auth.onCorreo(correo)
        auth.onClave("1234")
        auth.iniciarSesion()
        advanceUntilIdle()

        assertEquals("Error de lectura", auth.ui.value.error)
        assertFalse(auth.ui.value.cargando)
        assertNull(auth.ui.value.usuario)
    }

    @Test
    fun equipoExigeCodigoYMarcaYAlEditarLimpiaLosErrores() = runTest {
        formulario.guardar()
        advanceUntilIdle()
        assertEquals("Ingresa el código interno", formulario.ui.value.errorCodigo)
        assertEquals("Ingresa la marca", formulario.ui.value.errorMarca)
        coVerify(exactly = 0) { equipos.insertar(any()) }

        formulario.onCodigo("EQ-1")
        assertNull(formulario.ui.value.errorCodigo)
        assertEquals("Ingresa la marca", formulario.ui.value.errorMarca)
        formulario.onMarca("Marca")
        assertNull(formulario.ui.value.errorMarca)
    }

    @Test
    fun equipoValidoSeNormalizaYSeMarcaComoGuardado() = runTest {
        val esperado = Equipo(codigoInterno = "EQ-1", tipo = "Tablet", marca = "Marca")
        coEvery { equipos.insertar(esperado) } returns 1L
        formulario.onCodigo(" eq-1 ")
        formulario.onTipo("Tablet")
        formulario.onMarca(" Marca ")
        formulario.guardar()
        advanceUntilIdle()

        coVerify(exactly = 1) { equipos.insertar(esperado) }
        assertTrue(formulario.ui.value.guardado)
        assertFalse(formulario.ui.value.guardando)
        assertNull(formulario.ui.value.error)
    }

    @Test
    fun codigoDuplicadoDevueltoPorRepositorioMuestraError() = runTest {
        val mensaje = "Ya existe un equipo con el código EQ-1"
        coEvery { equipos.insertar(any()) } throws IllegalArgumentException(mensaje)
        formulario.onCodigo("EQ-1")
        formulario.onMarca("Marca")
        formulario.guardar()
        advanceUntilIdle()

        assertEquals(mensaje, formulario.ui.value.error)
        assertFalse(formulario.ui.value.guardado)
        assertFalse(formulario.ui.value.guardando)
    }
}
