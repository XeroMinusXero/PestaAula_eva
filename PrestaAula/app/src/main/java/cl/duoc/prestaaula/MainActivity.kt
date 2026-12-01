package cl.duoc.prestaaula

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.duoc.prestaaula.ui.navigation.AppNavigation
import cl.duoc.prestaaula.ui.theme.PrestaAulaTheme

/** Actividad real de entrada; PrestaAulaApp es el contenedor Application. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrestaAulaTheme { AppNavigation() }
        }
    }
}
