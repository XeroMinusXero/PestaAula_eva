@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Disponibilidad
import cl.duoc.prestaaula.model.EquipoDisponibilidad
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.SelectorBloques
import cl.duoc.prestaaula.ui.components.colorDisponibilidad
import cl.duoc.prestaaula.viewmodel.DisponibilidadViewModel
import java.time.Instant
import java.time.ZoneOffset

@Composable
fun DisponibilidadScreen(
    vm: DisponibilidadViewModel,
    puedeReservar: Boolean,
    onReservar: (Long, String, Int, Int) -> Unit,
    onHistorial: ((Long) -> Unit)?,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    var mostrarCalendario by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.cargar() }

    if (mostrarCalendario) {
        // Material 3 ya es una dependencia del proyecto; no se agrega otra biblioteca.
        val fechaActual = ui.fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val calendario = rememberDatePickerState(initialSelectedDateMillis = fechaActual)

        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    calendario.selectedDateMillis?.let { milisegundos ->
                        val fecha = Instant.ofEpochMilli(milisegundos)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                        vm.elegirFecha(fecha)
                    }
                    mostrarCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = calendario)
        }
    }

    PantallaBase("Disponibilidad", onVolver) { padding ->
        Column(
            Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { vm.cambiarDia(-1) }) { Text("Anterior") }
                TextButton(onClick = { mostrarCalendario = true }) {
                    Text("${ui.fecha.format(Formatos.FECHA)} ▾", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = { vm.cambiarDia(1) }) { Text("Siguiente") }
            }
            SelectorBloques("Desde el bloque", ui.bloqueDesde, vm::elegirDesde)
            SelectorBloques("Hasta el bloque", ui.bloqueHasta, vm::elegirHasta)

            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = ui.filtroTipo == null, onClick = { vm.filtrar(null) }, label = { Text("Todos") })
                ui.tipos.forEach { tipo ->
                    FilterChip(
                        selected = ui.filtroTipo == tipo,
                        onClick = { vm.filtrar(tipo) },
                        label = { Text(tipo) }
                    )
                }
            }

            MensajeError(ui.error)
            if (ui.cargando) Cargando()

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(ui.visibles, key = { it.equipo.id }) { item ->
                    TarjetaEquipo(
                        item = item,
                        puedeReservar = puedeReservar,
                        onReservar = {
                            onReservar(item.equipo.id, ui.fecha.toString(), ui.bloqueDesde, ui.bloqueHasta)
                        },
                        onHistorial = onHistorial?.let { h -> { h(item.equipo.id) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaEquipo(
    item: EquipoDisponibilidad,
    puedeReservar: Boolean,
    onReservar: () -> Unit,
    onHistorial: (() -> Unit)?
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(item.equipo.codigoInterno, style = MaterialTheme.typography.titleSmall)
                    Text("${item.equipo.tipo} ${item.equipo.marca}", style = MaterialTheme.typography.bodyMedium)
                }
                val etiqueta = when (item.estadoPrestamo) {
                    EstadoPrestamo.RESERVADO -> "Reservado"
                    EstadoPrestamo.RETIRADO -> "Prestado"
                    else -> item.estado.etiqueta
                }
                Etiqueta(etiqueta, colorDisponibilidad(item.estado))
            }
            if (item.estado == Disponibilidad.OCUPADO && item.docenteResponsable != null) {
                val accion = if (item.estadoPrestamo == EstadoPrestamo.RETIRADO) "Prestado" else "Reservado"
                Text(
                    "$accion por ${item.docenteResponsable}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (puedeReservar && item.estado == Disponibilidad.LIBRE) {
                    Button(onClick = onReservar) { Text("Reservar") }
                }
                if (onHistorial != null) {
                    TextButton(onClick = onHistorial) { Text("Historial") }
                }
            }
        }
    }
}
