package cl.duoc.prestaaula.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.TarjetaEquipo
import cl.duoc.prestaaula.ui.components.TarjetaPrestamo
import cl.duoc.prestaaula.ui.components.colorEstadoEquipo
import cl.duoc.prestaaula.viewmodel.HistorialViewModel

@Composable
fun HistorialScreen(vm: HistorialViewModel, equipoId: Long, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(equipoId) { vm.cargar(equipoId) }

    PantallaBase("Historial del equipo", onVolver) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            ui.equipo?.let { e ->
                item { TarjetaEquipo(e, etiqueta = { Etiqueta(e.estado.etiqueta, colorEstadoEquipo(e.estado)) }) }
            }
            item {
                Column {
                    MensajeError(ui.error)
                    if (ui.cargando) Cargando()
                }
            }
            if (!ui.cargando && ui.items.isEmpty()) {
                item { EstadoVacio(Icons.Filled.History, "Este equipo aún no tiene préstamos") }
            } else if (ui.items.isNotEmpty()) {
                item { Text("Préstamos (${ui.items.size})", style = MaterialTheme.typography.titleMedium) }
            }
            items(ui.items, key = { it.prestamo.id }) { d ->
                TarjetaPrestamo(d, mostrarDocente = true, onVerFoto = { vm.verFoto(d.prestamo.id) })
            }
        }
    }

    if (ui.cargandoFoto) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text("Abriendo foto...") },
            text = { Cargando() }
        )
    }
    ui.foto?.let { bytes ->
        val imagen = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
        AlertDialog(
            onDismissRequest = vm::cerrarFoto,
            confirmButton = { TextButton(onClick = vm::cerrarFoto) { Text("Cerrar") } },
            title = { Text("Foto de la devolución") },
            text = {
                if (imagen != null) {
                    Image(
                        bitmap = imagen,
                        contentDescription = "Foto del estado del equipo al devolverlo",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text("La foto no se pudo mostrar.")
                }
            }
        )
    }
}
