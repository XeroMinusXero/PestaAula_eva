package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Feriado
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.viewmodel.FeriadosViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Feriados nacionales de Chile obtenidos con Retrofit desde la API externa Nager.Date. */
@Composable
fun FeriadosScreen(vm: FeriadosViewModel, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }
    val hoy = LocalDate.now()

    PantallaBase("Feriados", onVolver) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { vm.cargar(ui.anio - 1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Año anterior")
                    }
                    Text(
                        "${ui.anio}",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    FilledTonalIconButton(onClick = { vm.cargar(ui.anio + 1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Año siguiente")
                    }
                }
            }

            // Próximo feriado destacado
            ui.proximo?.takeIf { ui.anio == hoy.year }?.let { f ->
                item {
                    val dias = ChronoUnit.DAYS.between(hoy, f.fecha)
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Próximo feriado", style = MaterialTheme.typography.labelLarge)
                            Text(f.nombre, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                f.fecha.format(Formatos.FECHA_LARGA).replaceFirstChar { it.uppercase() } +
                                    when (dias) {
                                        0L -> " · hoy"
                                        1L -> " · mañana"
                                        else -> " · en $dias días"
                                    },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "Fuente: API pública Nager.Date. En estos días no se puede reservar equipos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (ui.cargando) item { Cargando() }
            ui.error?.let { mensaje ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EstadoVacio(Icons.Filled.CloudOff, "No se pudieron cargar los feriados", mensaje)
                        Button(onClick = { vm.cargar() }, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
                    }
                }
            }
            if (!ui.cargando && ui.error == null && ui.feriados.isEmpty()) {
                item { EstadoVacio(Icons.Filled.Event, "Sin feriados para mostrar") }
            }

            // Lista agrupada por mes
            ui.feriados.groupBy { it.fecha.month }.forEach { (_, delMes) ->
                item {
                    Text(
                        delMes.first().fecha.format(Formatos.MES).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(delMes, key = { it.fecha.toString() + it.nombre }) { f ->
                    FilaFeriado(f, pasado = f.fecha.isBefore(hoy))
                }
            }
        }
    }
}

@Composable
private fun FilaFeriado(f: Feriado, pasado: Boolean) {
    Card(
        Modifier.fillMaxWidth().alpha(if (pasado) 0.55f else 1f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Insignia con el número del día
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${f.fecha.dayOfMonth}", style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(f.fecha.format(Formatos.DIA_CORTO), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(f.nombre, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (pasado) "Ya pasó" else f.fecha.format(Formatos.FECHA_LARGA).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
