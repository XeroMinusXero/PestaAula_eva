@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Disponibilidad
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.ui.components.CampoFecha
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.Seccion
import cl.duoc.prestaaula.ui.components.SelectorBloques
import cl.duoc.prestaaula.ui.components.TarjetaEquipo
import cl.duoc.prestaaula.ui.components.colorDisponibilidad
import cl.duoc.prestaaula.ui.components.iconoEquipo
import cl.duoc.prestaaula.viewmodel.DisponibilidadViewModel

/** Vista de disponibilidad por fecha y bloque (CRA, UTP y Finanzas). */
@Composable
fun DisponibilidadScreen(
    vm: DisponibilidadViewModel,
    onHistorial: ((Long) -> Unit)?,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }

    PantallaBase("Disponibilidad", onVolver) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            item {
                Seccion {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(onClick = { vm.cambiarDia(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Día anterior")
                        }
                        CampoFecha(ui.fecha, vm::elegirFecha, modifier = Modifier.weight(1f))
                        FilledTonalIconButton(onClick = { vm.cambiarDia(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Día siguiente")
                        }
                    }
                    SelectorBloques("Desde el bloque", ui.bloqueDesde, vm::elegirDesde)
                    SelectorBloques("Hasta el bloque", ui.bloqueHasta, vm::elegirHasta)
                }
            }
            item {
                OutlinedTextField(
                    value = ui.busqueda,
                    onValueChange = vm::onBusqueda,
                    label = { Text("Buscar equipo (código, marca o sala)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (ui.busqueda.isNotEmpty()) {
                            IconButton(onClick = { vm.onBusqueda("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = ui.filtroTipo == null, onClick = { vm.filtrar(null) }, label = { Text("Todos") })
                    ui.tipos.forEach { tipo ->
                        FilterChip(
                            selected = ui.filtroTipo == tipo,
                            onClick = { vm.filtrar(tipo) },
                            label = { Text(tipo) },
                            leadingIcon = { Icon(iconoEquipo(tipo), contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }
            item {
                Column {
                    MensajeError(ui.error)
                    if (ui.cargando && ui.todos.isEmpty()) Cargando()
                    Text(
                        "${ui.visibles.count { it.estado == Disponibilidad.LIBRE }} libres de ${ui.visibles.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!ui.cargando && ui.visibles.isEmpty()) {
                item {
                    EstadoVacio(
                        if (ui.busqueda.isBlank()) Icons.Filled.EventAvailable else Icons.Filled.Search,
                        if (ui.busqueda.isBlank()) "No hay equipos para mostrar" else "Ningún equipo coincide con \"${ui.busqueda}\""
                    )
                }
            }
            items(ui.visibles, key = { it.equipo.id }) { item ->
                val etiqueta = when (item.estadoPrestamo) {
                    EstadoPrestamo.RESERVADO -> "Reservado"
                    EstadoPrestamo.RETIRADO -> "Prestado"
                    else -> item.estado.etiqueta
                }
                val detalle = if (item.estado == Disponibilidad.OCUPADO && item.docenteResponsable != null) {
                    val accion = if (item.estadoPrestamo == EstadoPrestamo.RETIRADO) "Prestado" else "Reservado"
                    "$accion por ${item.docenteResponsable}"
                } else null
                TarjetaEquipo(
                    equipo = item.equipo,
                    etiqueta = { Etiqueta(etiqueta, colorDisponibilidad(item.estado)) },
                    detalle = detalle
                ) {
                    if (onHistorial != null) {
                        TextButton(onClick = { onHistorial(item.equipo.id) }) {
                            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  Ver historial")
                        }
                    }
                }
            }
        }
    }
}
