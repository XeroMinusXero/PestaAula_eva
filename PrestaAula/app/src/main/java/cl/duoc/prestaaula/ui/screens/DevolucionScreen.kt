package cl.duoc.prestaaula.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.ui.components.FotoEquipo
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.viewmodel.DevolucionViewModel
import cl.duoc.prestaaula.util.FotoStorage

@Composable
fun DevolucionScreen(vm: DevolucionViewModel, prestamoId: Long, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(prestamoId) { vm.cargar(prestamoId) }
    LaunchedEffect(ui.guardado) { if (ui.guardado) onVolver() }

    // Recurso nativo: cámara. Devuelve una miniatura que guardamos en almacenamiento interno.
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) vm.onFoto(FotoStorage.guardar(context, bitmap, prestamoId))
    }

    PantallaBase("Registrar devolución", onVolver) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ui.detalle?.let { d ->
                Text(d.equipoDescripcion, style = MaterialTheme.typography.titleMedium)
                Text("Docente: ${d.docenteNombre} · Curso: ${d.prestamo.curso}", style = MaterialTheme.typography.bodyMedium)
                if (d.prestamo.confirmacionDevolucionDocente == null) {
                    Text("El docente aún no ha confirmado la devolución.", color = MaterialTheme.colorScheme.error)
                }
            }

            Text("Estado del equipo", style = MaterialTheme.typography.labelLarge)
            EstadoDevolucion.values().forEach { opcion ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = ui.estado == opcion,
                            onClick = { vm.onEstado(opcion) },
                            role = Role.RadioButton
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = ui.estado == opcion, onClick = null)
                    Text(opcion.etiqueta, modifier = Modifier.padding(start = 8.dp))
                }
            }

            OutlinedTextField(
                value = ui.observaciones,
                onValueChange = vm::onObservaciones,
                label = { Text("Observaciones (ej: cargador faltante)") },
                isError = ui.errorObservaciones != null,
                supportingText = { if (ui.errorObservaciones != null) Text(ui.errorObservaciones!!) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(onClick = { camara.launch(null) }) {
                Text(if (ui.fotoPath == null) "Tomar foto del equipo" else "Repetir foto")
            }
            ui.fotoPath?.let { FotoEquipo(it) }

            MensajeError(ui.error)
            Button(
                onClick = vm::guardar,
                enabled = !ui.guardando && ui.detalle?.prestamo?.confirmacionDevolucionDocente != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (ui.guardando) "Guardando..." else "Confirmar devolución")
            }
        }
    }
}
