package cl.duoc.prestaaula

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.data.room.UsuarioEntity
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.repository.HorarioRepository
import cl.duoc.prestaaula.repository.UsuarioRepository
import cl.duoc.prestaaula.ui.screens.HomeScreen
import cl.duoc.prestaaula.ui.screens.HorarioScreen
import cl.duoc.prestaaula.ui.screens.LoginScreen
import cl.duoc.prestaaula.viewmodel.AuthViewModel
import cl.duoc.prestaaula.viewmodel.HorarioViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FormulariosComposeTest {
    @get:Rule
    val compose = createComposeRule()
    private lateinit var db: PrestaAulaDatabase

    @Before
    fun prepararBase() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(contexto, PrestaAulaDatabase::class.java).build()
    }

    @After
    fun cerrarBase() {
        db.close()
    }

    @Test
    fun loginMuestraCamposYBotonDeIngreso() {
        mostrarLogin()

        compose.onNode(hasText("Correo") and hasSetTextAction()).assertIsDisplayed()
        compose.onNode(hasText("Clave") and hasSetTextAction()).assertIsDisplayed()
        compose.onNodeWithText("Ingresar").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ingresoSinCorreoMuestraError() {
        mostrarLogin()

        compose.onNodeWithText("Ingresar").performScrollTo().performClick()
        compose.onNodeWithText("Ingresa un correo válido").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tocarBloqueHorarioLoSelecciona() {
        val repositorio = HorarioRepository(db)
        val docenteId = runBlocking {
            val id = db.usuarios().insertar(UsuarioEntity(nombre = "Docente", correo = "docente@example.com",
                clave = "sin-login", rol = "DOCENTE"))
            repositorio.guardarDia(id, dia = 1, bloques = setOf(1))
            id
        }
        val vm = HorarioViewModel(repositorio)
        compose.setContent { MaterialTheme { HorarioScreen(vm, docenteId, onVolver = {}) } }
        compose.waitUntil(timeoutMillis = 5_000) { vm.ui.value.seleccion == setOf(1) }

        val bloque = compose.onNodeWithTag("horario-bloque-1")
        bloque.performScrollTo().assertIsNotSelected().performClick().assertIsSelected()
    }

    @Test
    fun menuDePrestamosActivosSeMuestraParaCra() {
        val usuario = mutableStateOf(Usuario(1, "Persona de prueba", "usuario@example.com", Rol.DOCENTE))
        compose.setContent {
            MaterialTheme { HomeScreen(usuario.value, onNavegar = {}, onCerrarSesion = {}) }
        }
        compose.onNodeWithText("Préstamos activos").assertDoesNotExist()

        compose.runOnIdle { usuario.value = usuario.value.copy(rol = Rol.ENCARGADO_CRA) }

        compose.onNodeWithText("Préstamos activos").assertIsDisplayed()
    }

    private fun mostrarLogin() {
        val vm = AuthViewModel(UsuarioRepository(db))
        compose.setContent { MaterialTheme { LoginScreen(vm, onLoginExitoso = {}) } }
    }
}
