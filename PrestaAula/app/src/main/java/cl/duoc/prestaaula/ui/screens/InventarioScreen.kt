package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.colorEstadoEquipo
import cl.duoc.prestaaula.viewmodel.InventarioViewModel

@Composable
fun InventarioScreen(
    vm: InventarioViewModel,
    onNuevoEquipo: () -> Unit,
    onHistorial: (Long) -> Unit,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }

    PantallaBase(
        titulo = "Inventario",
        onVolver = onVolver,
        fab = {
            FloatingActionButton(onClick = onNuevoEquipo) {
                Icon(Icons.Default.Add, contentDescription = "Agregar equipo")
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            MensajeError(ui.error)
            if (ui.cargando) Cargando()
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
            ) {
                items(ui.equipos, key = { it.id }) { e ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(e.codigoInterno, style = MaterialTheme.typography.titleSmall)
                                    Text("${e.tipo} ${e.marca}", style = MaterialTheme.typography.bodyMedium)
                                }
                                Etiqueta(e.estado.etiqueta, colorEstadoEquipo(e.estado))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onHistorial(e.id) }) { Text("Historial") }
                                if (e.estado != EstadoEquipo.PRESTADO) {
                                    TextButton(onClick = { vm.alternarMantencion(e) }) {
                                        Text(if (e.estado == EstadoEquipo.EN_MANTENCION) "Habilitar" else "Enviar a mantención")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
