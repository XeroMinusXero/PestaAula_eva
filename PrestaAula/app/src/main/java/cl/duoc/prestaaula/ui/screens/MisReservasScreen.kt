package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import cl.duoc.prestaaula.viewmodel.MisReservasViewModel

@Composable
fun MisReservasScreen(vm: MisReservasViewModel, docenteId: Long, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(docenteId) { vm.cargar(docenteId) }

    PantallaBase("Mis reservas", onVolver) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            MensajeError(ui.error)
            if (ui.cargando) Cargando()
            if (!ui.cargando && ui.items.isEmpty()) {
                Text("Aún no tienes reservas.", style = MaterialTheme.typography.bodyMedium)
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(ui.items, key = { it.prestamo.id }) { d ->
                    TarjetaPrestamo(d, mostrarDocente = false) {
                        when (d.prestamo.estado) {
                            EstadoPrestamo.RESERVADO -> OutlinedButton(
                                onClick = { vm.cancelar(d.prestamo.id, docenteId) }
                            ) { Text("Cancelar reserva") }
                            EstadoPrestamo.RETIRADO -> {
                                when {
                                    d.prestamo.confirmacionRetiroDocente == null -> OutlinedButton(
                                        onClick = { vm.confirmarRetiro(d.prestamo.id, docenteId) }
                                    ) { Text("Confirmar retiro del equipo") }
                                    d.prestamo.confirmacionDevolucionDocente == null -> OutlinedButton(
                                        onClick = { vm.confirmarDevolucion(d.prestamo.id, docenteId) }
                                    ) { Text("Confirmar devolución al CRA") }
                                    else -> Text(
                                        "Devolución confirmada; pendiente de recepción por el CRA.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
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
