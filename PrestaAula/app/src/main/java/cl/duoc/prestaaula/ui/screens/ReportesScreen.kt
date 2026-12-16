@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.ui.components.AmbarAviso
import cl.duoc.prestaaula.ui.components.AzulInfo
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.GrisNeutro
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.RojoError
import cl.duoc.prestaaula.ui.components.TarjetaEquipo
import cl.duoc.prestaaula.ui.components.colorEstadoEquipo
import cl.duoc.prestaaula.viewmodel.OrdenReporte
import cl.duoc.prestaaula.viewmodel.ReportesViewModel

@Composable
fun ReportesScreen(vm: ReportesViewModel, onHistorial: (Long) -> Unit, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }

    PantallaBase("Reportes", onVolver) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Indicador("Préstamos", ui.totalPrestamos, AzulInfo, Modifier.weight(1f))
                    Indicador("Incidencias", ui.totalIncidencias, RojoError, Modifier.weight(1f))
                    Indicador("Mantención", ui.enMantencion, AmbarAviso, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrdenReporte.values().forEach { o ->
                        FilterChip(selected = ui.orden == o, onClick = { vm.ordenar(o) }, label = { Text(o.etiqueta) })
                    }
                }
            }
            item {
                Column {
                    MensajeError(ui.error)
                    if (ui.cargando && ui.resumen.isEmpty()) Cargando()
                }
            }
            if (!ui.cargando && ui.resumen.isEmpty()) {
                item { EstadoVacio(Icons.Filled.Assessment, "Aún no hay datos para reportar") }
            }
            items(ui.ordenado, key = { it.equipo.id }) { r ->
                TarjetaEquipo(
                    equipo = r.equipo,
                    etiqueta = { Etiqueta(r.equipo.estado.etiqueta, colorEstadoEquipo(r.equipo.estado)) },
                    detalle = "Último responsable: ${r.ultimoResponsable ?: "sin registros"}"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Etiqueta("Usos: ${r.totalPrestamos}", GrisNeutro)
                        if (r.incidencias > 0) Etiqueta("Incidencias: ${r.incidencias}", RojoError)
                    }
                    TextButton(onClick = { onHistorial(r.equipo.id) }) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  Ver historial")
                    }
                }
            }
        }
    }
}

@Composable
private fun Indicador(titulo: String, valor: Int, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))) {
        Column(Modifier.padding(12.dp).fillMaxWidth()) {
            Text("$valor", style = MaterialTheme.typography.headlineMedium, color = color)
            Text(titulo, style = MaterialTheme.typography.bodySmall)
        }
    }
}
