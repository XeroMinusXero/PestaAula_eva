package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.viewmodel.FeriadosViewModel

/** Feriados nacionales de Chile obtenidos con Retrofit desde la API externa Nager.Date. */
@Composable
fun FeriadosScreen(vm: FeriadosViewModel, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }

    PantallaBase("Feriados ${ui.anio}", onVolver) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { vm.cargar(ui.anio - 1) }) { Text("Año anterior") }
                OutlinedButton(onClick = { vm.cargar(ui.anio + 1) }) { Text("Año siguiente") }
            }
            Text("Fuente: API pública Nager.Date (date.nager.at)", style = MaterialTheme.typography.bodySmall)
            MensajeError(ui.error)
            if (ui.cargando) Cargando()
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(ui.feriados, key = { it.fecha.toString() + it.nombre }) { f ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(f.nombre, style = MaterialTheme.typography.titleSmall)
                            Text(f.fecha.format(Formatos.FECHA), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
