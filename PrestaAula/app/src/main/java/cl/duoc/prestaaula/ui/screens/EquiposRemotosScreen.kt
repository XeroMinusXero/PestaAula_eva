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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.TIPOS_EQUIPO
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.VerdeOk
import cl.duoc.prestaaula.ui.components.colorEstadoEquipo
import cl.duoc.prestaaula.viewmodel.EquiposRemotosViewModel
import androidx.compose.foundation.lazy.rememberLazyListState

/** Inventario guardado en el microservicio ms-equipos: crear, editar, eliminar y cambiar estado. */
@Composable
fun EquiposRemotosScreen(vm: EquiposRemotosViewModel, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }

    // Al pulsar "Editar", sube al formulario para que se vea.
    val estadoLista = rememberLazyListState()
    LaunchedEffect(ui.editandoId) {
        if (ui.editandoId != null) estadoLista.animateScrollToItem(0)
    }

    PantallaBase(
        titulo = "Inventario en servidor",
        onVolver = onVolver,
        acciones = { TextButton(onClick = vm::cargar) { Text("Recargar") } }
    ) { padding ->
        LazyColumn(
            state = estadoLista,
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (ui.editandoId == null) "Nuevo equipo" else "Editar equipo",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = ui.codigo,
                            onValueChange = vm::onCodigo,
                            label = { Text("Código interno (ej: NTB-004)") },
                            singleLine = true,
                            isError = ui.errorCodigo != null,
                            supportingText = { if (ui.errorCodigo != null) Text(ui.errorCodigo!!) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TIPOS_EQUIPO.forEach { tipo ->
                                FilterChip(selected = ui.tipo == tipo, onClick = { vm.onTipo(tipo) }, label = { Text(tipo) })
                            }
                        }
                        OutlinedTextField(
                            value = ui.marca,
                            onValueChange = vm::onMarca,
                            label = { Text("Marca") },
                            singleLine = true,
                            isError = ui.errorMarca != null,
                            supportingText = { if (ui.errorMarca != null) Text(ui.errorMarca!!) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = vm::guardar, enabled = !ui.cargando) {
                                Text(if (ui.editandoId == null) "Crear en servidor" else "Guardar cambios")
                            }
                            if (ui.editandoId != null) {
                                OutlinedButton(onClick = vm::cancelarEdicion) { Text("Cancelar") }
                            }
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = vm::copiarAlInventarioLocal, modifier = Modifier.fillMaxWidth()) {
                    Text("Copiar equipos nuevos al inventario local")
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MensajeError(ui.error)
                    ui.mensaje?.let { Text(it, color = VerdeOk, style = MaterialTheme.typography.bodyMedium) }
                    if (ui.cargando) Cargando()
                }
            }
            items(ui.equipos, key = { it.id }) { e ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(e.codigoInterno, style = MaterialTheme.typography.titleSmall)
                                Text("${e.tipo} ${e.marca} · id ${e.id}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Etiqueta(e.estado.etiqueta, colorEstadoEquipo(e.estado))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { vm.editar(e) }) { Text("Editar") }
                            if (e.estado != EstadoEquipo.PRESTADO) {
                                TextButton(onClick = { vm.alternarMantencion(e) }) {
                                    Text(if (e.estado == EstadoEquipo.EN_MANTENCION) "Habilitar" else "Mantención")
                                }
                                TextButton(onClick = { vm.eliminar(e) }) { Text("Eliminar") }
                            }
                        }
                    }
                }
            }
        }
    }
}
