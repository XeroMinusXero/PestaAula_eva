package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.viewmodel.AuthViewModel

@Composable
fun LoginScreen(vm: AuthViewModel, onLoginExitoso: () -> Unit) {
    val ui by vm.ui.collectAsState()

    LaunchedEffect(ui.usuario) {
        if (ui.usuario != null) onLoginExitoso()
    }

    // Texto oscuro para que sea legible sobre el fondo claro del login.
    val colorTexto = Color.Black
    val coloresCampos = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colorTexto,
        unfocusedTextColor = colorTexto,
        focusedLabelColor = colorTexto,
        unfocusedLabelColor = colorTexto,
        focusedPlaceholderColor = colorTexto,
        unfocusedPlaceholderColor = colorTexto,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("PrestaAula", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        Text("Colegio Marcela Paz · Préstamo de recursos", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = ui.correo,
            onValueChange = vm::onCorreo,
            label = { Text("Correo") },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colorTexto),
            colors = coloresCampos,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ui.clave,
            onValueChange = vm::onClave,
            label = { Text("Clave") },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colorTexto),
            colors = coloresCampos,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        MensajeError(ui.error)
        Button(onClick = vm::iniciarSesion, enabled = !ui.cargando, modifier = Modifier.fillMaxWidth()) {
            Text(if (ui.cargando) "Ingresando..." else "Ingresar")
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Usuarios de prueba (clave 1234):\n" +
                "cra@colegiomp.cl · carlos@colegiomp.cl\n" +
                "utp@colegiomp.cl · finanzas@colegiomp.cl",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
