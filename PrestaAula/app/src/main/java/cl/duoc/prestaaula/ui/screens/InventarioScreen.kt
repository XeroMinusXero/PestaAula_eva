@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.normalizarTexto
import cl.duoc.prestaaula.ui.components.AmbarAviso
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.RojoError
import cl.duoc.prestaaula.ui.components.TarjetaEquipo
import cl.duoc.prestaaula.ui.components.VerdeOk
import cl.duoc.prestaaula.ui.components.colorEstadoEquipo
import cl.duoc.prestaaula.ui.components.iconoEquipo
import cl.duoc.prestaaula.viewmodel.InventarioViewModel

@Composable
fun InventarioScreen(
    vm: InventarioViewModel,
    onNuevoEquipo: () -> Unit,
    onEditar: (Long) -> Unit,
    onHistorial: (Long) -> Unit,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    var busqueda by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.cargar() }

    val tipos = ui.equipos.map { it.tipo }.distinct().sorted()
    val texto = normalizarTexto(busqueda.trim())
    val visibles = ui.equipos
        .filter { tipo == null || it.tipo == tipo }
        .filter {
            texto.isEmpty() ||
                normalizarTexto("${it.codigoInterno} ${it.tipo} ${it.marca} ${it.ubicacion.orEmpty()}").contains(texto)
        }

    PantallaBase(
        titulo = "Inventario",
        onVolver = onVolver,
        fab = {
            ExtendedFloatingActionButton(
                onClick = onNuevoEquipo,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Agregar equipo") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
        ) {
            // Resumen del inventario
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Contador("Disponibles", ui.equipos.count { it.estado == EstadoEquipo.DISPONIBLE }, VerdeOk, Modifier.weight(1f))
                    Contador("Prestados", ui.equipos.count { it.estado == EstadoEquipo.PRESTADO }, RojoError, Modifier.weight(1f))
                    Contador("Mantención", ui.equipos.count { it.estado == EstadoEquipo.EN_MANTENCION }, AmbarAviso, Modifier.weight(1f))
                }
            }
            item {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    label = { Text("Buscar por código, marca o sala") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (busqueda.isNotEmpty()) {
                            IconButton(onClick = { busqueda = "" }) {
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
                    FilterChip(selected = tipo == null, onClick = { tipo = null }, label = { Text("Todos") })
                    tipos.forEach { t ->
                        FilterChip(
                            selected = tipo == t,
                            onClick = { tipo = t },
                            label = { Text(t) },
                            leadingIcon = { Icon(iconoEquipo(t), contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }
            item {
                Column {
                    MensajeError(ui.error)
                    if (ui.cargando && ui.equipos.isEmpty()) Cargando()
                }
            }
            if (!ui.cargando && visibles.isEmpty()) {
                item {
                    EstadoVacio(
                        Icons.Filled.Devices,
                        if (ui.equipos.isEmpty()) "Aún no hay equipos" else "Sin resultados",
                        if (ui.equipos.isEmpty()) "Agrega el primero con el botón de abajo." else "Prueba con otra búsqueda o tipo."
                    )
                }
            }
            items(visibles, key = { it.id }) { e ->
                TarjetaEquipo(
                    equipo = e,
                    etiqueta = { Etiqueta(e.estado.etiqueta, colorEstadoEquipo(e.estado)) },
                    detalle = if (e.remotoId != null) "Incorporado desde el catálogo institucional" else null
                ) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(onClick = { onEditar(e.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  Editar")
                        }
                        TextButton(onClick = { onHistorial(e.id) }) {
                            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  Historial")
                        }
                        if (e.estado != EstadoEquipo.PRESTADO) {
                            TextButton(onClick = { vm.alternarMantencion(e) }) {
                                if (e.estado == EstadoEquipo.EN_MANTENCION) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Habilitar")
                                } else {
                                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Enviar a mantención")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tarjeta pequeña con un número grande: "5 Disponibles". */
@Composable
private fun Contador(titulo: String, valor: Int, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))
    ) {
        Column(Modifier.padding(12.dp).fillMaxWidth()) {
            Text("$valor", style = MaterialTheme.typography.headlineMedium, color = color)
            Text(titulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
