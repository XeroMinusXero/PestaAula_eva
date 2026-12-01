@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.TIPOS_EQUIPO
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.viewmodel.EquipoFormViewModel

@Composable
fun EquipoFormScreen(vm: EquipoFormViewModel, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(ui.guardado) { if (ui.guardado) onVolver() }

    PantallaBase("Nuevo equipo", onVolver) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = ui.codigo,
                onValueChange = vm::onCodigo,
                label = { Text("Código interno (ej: NTB-004)") },
                singleLine = true,
                isError = ui.errorCodigo != null,
                supportingText = { if (ui.errorCodigo != null) Text(ui.errorCodigo!!) },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Tipo", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TIPOS_EQUIPO.forEach { tipo ->
                    FilterChip(selected = ui.tipo == tipo, onClick = { vm.onTipo(tipo) }, label = { Text(tipo) })
                }
            }

            OutlinedTextField(
                value = ui.marca,
                onValueChange = vm::onMarca,
                label = { Text("Marca") },
                singleLine = true,
                isError = ui.errorMarca != null,
                supportingText = { if (ui.errorMarca != null) Text(ui.errorMarca!!) },
                modifier = Modifier.fillMaxWidth()
            )

            MensajeError(ui.error)
            Button(onClick = vm::guardar, enabled = !ui.guardando, modifier = Modifier.fillMaxWidth()) {
                Text(if (ui.guardando) "Guardando..." else "Guardar equipo")
            }
        }
    }
}
