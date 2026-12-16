package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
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
import cl.duoc.prestaaula.ui.components.AzulInfo
import cl.duoc.prestaaula.ui.components.Aviso
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.TarjetaPrestamo
import cl.duoc.prestaaula.viewmodel.MisReservasViewModel

@Composable
fun MisReservasScreen(
    vm: MisReservasViewModel,
    docenteId: Long,
    onPedirEquipo: () -> Unit,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(docenteId) { vm.cargar(docenteId) }

    val activas = ui.items.filter { it.prestamo.estado == EstadoPrestamo.RESERVADO || it.prestamo.estado == EstadoPrestamo.RETIRADO }
    val anteriores = ui.items - activas.toSet()

    PantallaBase(
        titulo = "Mis reservas",
        onVolver = onVolver,
        fab = {
            ExtendedFloatingActionButton(
                onClick = onPedirEquipo,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Pedir equipo") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
        ) {
            item {
                Column {
                    MensajeError(ui.error)
                    if (ui.cargando && ui.items.isEmpty()) Cargando()
                }
            }
            if (!ui.cargando && ui.items.isEmpty()) {
                item {
                    EstadoVacio(Icons.AutoMirrored.Filled.List, "Aún no tienes reservas", "Usa \"Pedir equipo\" para reservar uno.")
                }
            }
            if (activas.isNotEmpty()) {
                item { Text("Activas", style = MaterialTheme.typography.titleMedium) }
                items(activas, key = { it.prestamo.id }) { d ->
                    TarjetaPrestamo(d, mostrarDocente = false) {
                        when (d.prestamo.estado) {
                            EstadoPrestamo.RESERVADO -> OutlinedButton(
                                onClick = { vm.cancelar(d.prestamo.id, docenteId) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Cancelar reserva") }
                            EstadoPrestamo.RETIRADO -> when {
                                d.prestamo.confirmacionRetiroDocente == null -> Button(
                                    onClick = { vm.confirmarRetiro(d.prestamo.id, docenteId) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Confirmar que recibí el equipo") }
                                d.prestamo.confirmacionDevolucionDocente == null -> Button(
                                    onClick = { vm.confirmarDevolucion(d.prestamo.id, docenteId) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Confirmar devolución al CRA") }
                                else -> Aviso("Devolución confirmada. Falta que el CRA lo reciba.", AzulInfo)
                            }
                            else -> Unit
                        }
                    }
                }
            }
            if (anteriores.isNotEmpty()) {
                item { Text("Anteriores", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                items(anteriores, key = { it.prestamo.id }) { d -> TarjetaPrestamo(d, mostrarDocente = false) }
            }
        }
    }
}
