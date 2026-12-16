package cl.duoc.prestaaula

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.UsuarioRepository
import cl.duoc.prestaaula.ui.components.SelectorBloques
import cl.duoc.prestaaula.ui.screens.EquipoFormScreen
import cl.duoc.prestaaula.ui.screens.LoginScreen
import cl.duoc.prestaaula.repository.Conectividad
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.viewmodel.AuthViewModel
import cl.duoc.prestaaula.viewmodel.EquipoFormViewModel
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de interfaz que complementan FormulariosComposeTest:
 * más errores del login, un login contra ms-usuarios (falso, en memoria), el selector
 * de bloques, los errores del formulario de equipos y el aviso "sin conexión".
 */
@RunWith(AndroidJUnit4::class)
class PantallasComposeTest {

    @get:Rule val compose = createComposeRule()
    private lateinit var db: PrestaAulaDatabase

    @Before fun prepararBase() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(contexto, PrestaAulaDatabase::class.java).build()
    }

    @After fun cerrarBase() {
        db.close()
        Conectividad.marcarEnLinea()
    }

    private fun campo(etiqueta: String) = compose.onNode(hasText(etiqueta) and hasSetTextAction())

    // ---------------- Login ----------------

    private var loginExitoso = false

    private fun mostrarLogin() {
        val vm = AuthViewModel(UsuarioRepository(UsuariosApiFalsa(), db.usuarios(), db.sesion()))
        compose.setContent { MaterialTheme { LoginScreen(vm) { loginExitoso = true } } }
    }

    @Test fun correoSinArrobaMuestraError() {
        mostrarLogin()
        campo("Correo").performTextInput("carlos.colegiomp.cl")
        campo("Clave").performTextInput("1234")
        compose.onNodeWithText("Ingresar").performScrollTo().performClick()

        compose.onNodeWithText("Ingresa un correo válido").performScrollTo().assertIsDisplayed()
    }

    @Test fun claveVaciaMuestraError() {
        mostrarLogin()
        campo("Correo").performTextInput("carlos@colegiomp.cl")
        compose.onNodeWithText("Ingresar").performScrollTo().performClick()

        compose.onNodeWithText("Ingresa tu clave").performScrollTo().assertIsDisplayed()
    }

    @Test fun credencialesCorrectasInicianSesion() {
        mostrarLogin()
        campo("Correo").performTextInput("carlos@colegiomp.cl")
        campo("Clave").performTextInput("1234")
        compose.onNodeWithText("Ingresar").performScrollTo().performClick()

        // Espera la respuesta del servicio, sin Thread.sleep: falla si pasan más de 5 segundos.
        compose.waitUntil(timeoutMillis = 5_000) { loginExitoso }
    }

    // ---------------- Selector de bloques de la reserva ----------------

    @Test fun sePuedeSeleccionarUnBloqueDeLaReserva() {
        compose.setContent {
            MaterialTheme {
                var seleccionado by remember { mutableIntStateOf(0) }
                Column {
                    SelectorBloques("Bloque inicial", seleccionado) { seleccionado = it }
                    Text("Bloque elegido: ${seleccionado + 1}")
                }
            }
        }
        compose.onNodeWithText("1° 08:00").assertIsSelected()

        compose.onNodeWithText("2° 08:45").performClick()

        compose.onNodeWithText("2° 08:45").assertIsSelected()
        compose.onNodeWithText("1° 08:00").assertIsNotSelected()
        compose.onNodeWithText("Bloque elegido: 2").assertIsDisplayed()
    }

    // ---------------- Formulario de equipos ----------------

    @Test fun guardarEquipoSinDatosMuestraErrores() {
        val vm = EquipoFormViewModel(EquipoRepository(EquiposApiFalsa(), PrestamosApiFalsa(), db.equipos()))
        compose.setContent { MaterialTheme { EquipoFormScreen(vm, onVolver = {}) } }

        compose.onNodeWithText("Guardar equipo").performScrollTo().performClick()

        compose.onNodeWithText("Ingresa el código interno").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ingresa la marca").performScrollTo().assertIsDisplayed()
    }

    // ---------------- Aviso sin conexión ----------------

    @Test fun sinConexionSeMuestraElAvisoEnLaPantalla() {
        compose.setContent { MaterialTheme { PantallaBase("Inventario") { Text("contenido") } } }
        compose.onNodeWithText("Sin conexión", substring = true).assertDoesNotExist()

        compose.runOnIdle { Conectividad.marcarSinConexion() }

        compose.onNodeWithText("Sin conexión", substring = true).assertIsDisplayed()
    }
}
