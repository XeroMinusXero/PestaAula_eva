@file:OptIn(ExperimentalMaterial3Api::class)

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.RojoError
import cl.duoc.prestaaula.ui.components.GrisNeutro
import cl.duoc.prestaaula.ui.components.colorEstadoEquipo
import cl.duoc.prestaaula.viewmodel.OrdenReporte
import cl.duoc.prestaaula.viewmodel.ReportesViewModel

@Composable
fun ReportesScreen(vm: ReportesViewModel, onHistorial: (Long) -> Unit, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }

    PantallaBase("Reportes", onVolver) { padding ->
        Column(
            Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Préstamos: ${ui.totalPrestamos} · Incidencias: ${ui.totalIncidencias} · En mantención: ${ui.enMantencion}",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrdenReporte.values().forEach { o ->
                    FilterChip(selected = ui.orden == o, onClick = { vm.ordenar(o) }, label = { Text(o.etiqueta) })
                }
            }
            MensajeError(ui.error)
            if (ui.cargando) Cargando()

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(ui.ordenado, key = { it.equipo.id }) { r ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.equipo.codigoInterno, style = MaterialTheme.typography.titleSmall)
                                    Text("${r.equipo.tipo} ${r.equipo.marca}", style = MaterialTheme.typography.bodyMedium)
                                }
                                Etiqueta(r.equipo.estado.etiqueta, colorEstadoEquipo(r.equipo.estado))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Etiqueta("Usos: ${r.totalPrestamos}", GrisNeutro)
                                if (r.incidencias > 0) Etiqueta("Incidencias: ${r.incidencias}", RojoError)
                            }
                            Text(
                                "Último responsable: ${r.ultimoResponsable ?: "sin registros"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(onClick = { onHistorial(r.equipo.id) }) { Text("Ver historial") }
                        }
                    }
                }
            }
        }
    }
}
