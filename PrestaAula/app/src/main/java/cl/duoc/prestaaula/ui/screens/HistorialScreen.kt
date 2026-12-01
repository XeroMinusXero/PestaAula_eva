package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.TarjetaPrestamo
import cl.duoc.prestaaula.viewmodel.HistorialViewModel

@Composable
fun HistorialScreen(vm: HistorialViewModel, equipoId: Long, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(equipoId) { vm.cargar(equipoId) }

    PantallaBase("Historial", onVolver) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            ui.equipo?.let {
                Text("${it.tipo} ${it.marca} · ${it.codigoInterno}", style = MaterialTheme.typography.titleMedium)
            }
            MensajeError(ui.error)
            if (ui.cargando) Cargando()
            if (!ui.cargando && ui.items.isEmpty()) {
                Text("Este equipo aún no tiene préstamos.", style = MaterialTheme.typography.bodyMedium)
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(ui.items, key = { it.prestamo.id }) { d ->
                    TarjetaPrestamo(d, mostrarDocente = true)
                }
            }
        }
    }
}
