package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import cl.duoc.prestaaula.ui.components.Cargando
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

    PantallaBase("Préstamos activos", onVolver) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            MensajeError(ui.error)
            if (ui.cargando) Cargando()
            if (!ui.cargando && ui.items.isEmpty()) {
                Text("No hay reservas ni préstamos activos.", style = MaterialTheme.typography.bodyMedium)
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(ui.items, key = { it.prestamo.id }) { d ->
                    TarjetaPrestamo(d, mostrarDocente = true) {
                        when (d.prestamo.estado) {
                            EstadoPrestamo.RESERVADO -> Button(
                                onClick = { vm.entregar(d.prestamo.id) }
                            ) { Text("Registrar entrega") }
                            EstadoPrestamo.RETIRADO -> {
                                if (d.prestamo.confirmacionDevolucionDocente != null) {
                                    Button(onClick = { onDevolucion(d.prestamo.id) }) {
                                        Text("Registrar devolución")
                                    }
                                } else {
                                    Text("Pendiente de confirmación de devolución del docente")
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}
