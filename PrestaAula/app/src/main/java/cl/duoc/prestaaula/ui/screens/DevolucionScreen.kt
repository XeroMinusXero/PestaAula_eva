@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.ui.components.AmbarAviso
import cl.duoc.prestaaula.ui.components.Aviso
import cl.duoc.prestaaula.ui.components.FotoEquipo
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.Seccion
import cl.duoc.prestaaula.ui.components.TarjetaPrestamo
import cl.duoc.prestaaula.ui.components.TituloSeccion
import cl.duoc.prestaaula.ui.components.colorEstadoDevolucion
import cl.duoc.prestaaula.util.FotoStorage
import cl.duoc.prestaaula.viewmodel.DevolucionViewModel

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
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ui.detalle?.let { d ->
                TarjetaPrestamo(d, mostrarDocente = true)
                if (d.prestamo.confirmacionDevolucionDocente == null) {
                    Aviso("El docente aún no ha confirmado la devolución.", AmbarAviso, Icons.Filled.Warning)
                }
            }

            Seccion {
                TituloSeccion("¿En qué estado llegó?", numero = 1)
                EstadoDevolucion.values().forEach { opcion ->
                    val seleccionado = ui.estado == opcion
                    val color = colorEstadoDevolucion(opcion)
                    Card(
                        onClick = { vm.onEstado(opcion) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (seleccionado) color.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        border = if (seleccionado) BorderStroke(2.dp, color) else null
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = seleccionado, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                when (opcion) {
                                    EstadoDevolucion.BUEN_ESTADO -> Icons.Filled.CheckCircle
                                    EstadoDevolucion.CON_DETALLES -> Icons.Filled.Warning
                                    EstadoDevolucion.DANADO -> Icons.Filled.Build
                                },
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(opcion.etiqueta, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if (ui.estado != EstadoDevolucion.BUEN_ESTADO) {
                    Text(
                        "El equipo quedará en mantención y se cancelarán sus reservas pendientes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Seccion {
                TituloSeccion("Observaciones y foto", numero = 2)
                OutlinedTextField(
                    value = ui.observaciones,
                    onValueChange = vm::onObservaciones,
                    label = { Text("Observaciones (ej: cargador faltante)") },
                    isError = ui.errorObservaciones != null,
                    supportingText = { ui.errorObservaciones?.let { Text(it) } },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { camara.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (ui.fotoPath == null) "Tomar foto del equipo" else "Repetir foto")
                }
                ui.fotoPath?.let { FotoEquipo(it) }
            }

            MensajeError(ui.error)
            Button(
                onClick = vm::guardar,
                enabled = !ui.guardando && ui.detalle?.prestamo?.confirmacionDevolucionDocente != null,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (ui.guardando) "Guardando..." else "Confirmar devolución")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
