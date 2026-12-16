package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.ui.components.AmbarAviso
import cl.duoc.prestaaula.ui.components.Aviso
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.TarjetaPrestamo
import cl.duoc.prestaaula.viewmodel.GestionPrestamosViewModel

@Composable
fun PrestamosScreen(
    vm: GestionPrestamosViewModel,
    onDevolucion: (Long) -> Unit,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }

    val porEntregar = ui.items.filter { it.prestamo.estado == EstadoPrestamo.RESERVADO }
    val enUso = ui.items.filter { it.prestamo.estado == EstadoPrestamo.RETIRADO }

    PantallaBase("Préstamos activos", onVolver) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            item {
                Column {
                    MensajeError(ui.error)
                    if (ui.cargando && ui.items.isEmpty()) Cargando()
                }
            }
            if (!ui.cargando && ui.items.isEmpty()) {
                item { EstadoVacio(Icons.Filled.SwapHoriz, "No hay reservas ni préstamos activos") }
            }
            if (porEntregar.isNotEmpty()) {
                item { Text("Por entregar (${porEntregar.size})", style = MaterialTheme.typography.titleMedium) }
                items(porEntregar, key = { it.prestamo.id }) { d ->
                    TarjetaPrestamo(d, mostrarDocente = true) {
                        Button(onClick = { vm.entregar(d.prestamo.id) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Registrar entrega")
                        }
                    }
                }
            }
            if (enUso.isNotEmpty()) {
                item {
                    Text("En uso (${enUso.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                }
                items(enUso, key = { it.prestamo.id }) { d ->
                    TarjetaPrestamo(d, mostrarDocente = true) {
                        if (d.prestamo.confirmacionDevolucionDocente != null) {
                            Button(onClick = { onDevolucion(d.prestamo.id) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Registrar devolución")
                            }
                        } else {
                            Aviso("Esperando que el docente confirme la devolución.", AmbarAviso, Icons.Filled.HourglassEmpty)
                        }
                    }
                }
            }
        }
    }
}
