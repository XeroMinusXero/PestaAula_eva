package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.SelectorBloques
import cl.duoc.prestaaula.viewmodel.ReservaViewModel
import cl.duoc.prestaaula.ui.components.SelectorFecha

@Composable
fun ReservaScreen(
    vm: ReservaViewModel,
    equipoId: Long,
    docenteId: Long,
    fechaISO: String,
    bloqueDesde: Int,
    bloqueHasta: Int,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(equipoId, fechaISO, bloqueDesde, bloqueHasta) {
        vm.configurarFechaYBloques(fechaISO, bloqueDesde, bloqueHasta)
        vm.cargar(equipoId)
    }
    LaunchedEffect(ui.guardado) { if (ui.guardado) onVolver() }

    val desde = BloquesHorarios.todos[ui.bloqueDesde]
    val hasta = BloquesHorarios.todos[ui.bloqueHasta]

    PantallaBase("Nueva reserva", onVolver) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                ui.equipo?.let { "${it.tipo} ${it.marca} · ${it.codigoInterno}" } ?: "Cargando equipo...",
                style = MaterialTheme.typography.titleMedium
            )

            SelectorFecha(ui.fechaTexto, vm::onFecha, error = ui.errorFecha)

            SelectorBloques("Bloque inicial", ui.bloqueDesde, vm::elegirDesde)
            SelectorBloques("Bloque final", ui.bloqueHasta, vm::elegirHasta)
            Text(
                "Horario: ${desde.inicio.format(Formatos.HORA)} – ${hasta.fin.format(Formatos.HORA)}",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = ui.curso,
                onValueChange = vm::onCurso,
                label = { Text("Curso (ej: 5°A)") },
                singleLine = true,
                isError = ui.errorCurso != null,
                supportingText = { if (ui.errorCurso != null) Text(ui.errorCurso!!) },
                modifier = Modifier.fillMaxWidth()
            )

            MensajeError(ui.error)
            Button(
                onClick = { vm.guardar(docenteId) },
                enabled = !ui.guardando && ui.equipo != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (ui.guardando) "Reservando..." else "Reservar")
            }
        }
    }
}
