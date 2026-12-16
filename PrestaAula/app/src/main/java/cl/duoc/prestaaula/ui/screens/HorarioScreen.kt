package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.ui.components.AzulInfo
import cl.duoc.prestaaula.ui.components.Aviso
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.MensajeExito
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.viewmodel.HorarioViewModel

private val DIAS = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")

@Composable
fun HorarioScreen(vm: HorarioViewModel, docenteId: Long, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(docenteId) { vm.cargar(docenteId) }

    PantallaBase("Mi horario disponible", onVolver) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Aviso(
                "Elige un día, toca los bloques en los que tienes clases y guarda. " +
                    "Solo podrás pedir equipos en esos bloques.",
                AzulInfo
            )
            // Los días se muestran en una fila para evitar ocupar toda la pantalla.
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DIAS.forEachIndexed { i, nombre ->
                    FilterChip(
                        selected = ui.dia == i + 1,
                        onClick = { vm.cambiarDia(i + 1) },
                        label = { Text(nombre) }
                    )
                }
            }
            Text("Bloques de ${DIAS[ui.dia - 1]}", style = MaterialTheme.typography.titleMedium)
            Text(
                "Toca un bloque para seleccionarlo o quitarlo. " +
                    "Seleccionados: ${ui.seleccion.size}",
                style = MaterialTheme.typography.bodySmall
            )
            // Grilla simple de dos columnas usando Row y FilterChip, que ya usa el proyecto.
            BloquesHorarios.todos.indices.toList().chunked(2).forEach { fila ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    fila.forEach { index ->
                        val bloque = BloquesHorarios.todos[index]
                        FilterChip(
                            selected = index in ui.seleccion,
                            onClick = { vm.alternarBloque(index) },
                            modifier = Modifier.weight(1f).testTag("horario-bloque-${bloque.numero}"),
                            label = {
                                Text(
                                    "${bloque.numero}° bloque\n" +
                                        "${bloque.inicio.format(Formatos.HORA)} – ${bloque.fin.format(Formatos.HORA)}",
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                    if (fila.size == 1) {
                        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    }
                }
            }
            MensajeError(ui.error)
            MensajeExito(ui.mensaje)
            Button(onClick = { vm.guardar(docenteId) }, enabled = !ui.guardando && !ui.cargando,
                modifier = Modifier.fillMaxWidth()) { Text("Guardar horario de ${DIAS[ui.dia - 1]}") }
        }
    }
}
