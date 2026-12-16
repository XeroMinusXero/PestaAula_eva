@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import cl.duoc.prestaaula.viewmodel.EquipoFormUi
import cl.duoc.prestaaula.model.prefijoCodigo
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import cl.duoc.prestaaula.ui.components.Cargando
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.TIPOS_EQUIPO
import cl.duoc.prestaaula.ui.components.IconoEquipo
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.Seccion
import cl.duoc.prestaaula.ui.components.TarjetaEquipo
import cl.duoc.prestaaula.ui.components.TituloSeccion
import cl.duoc.prestaaula.viewmodel.EquipoFormViewModel

@Composable
fun EquipoFormScreen(vm: EquipoFormViewModel, equipoId: Long? = null, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    var confirmarEliminar by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(equipoId) { if (equipoId != null) vm.cargar(equipoId) }
    LaunchedEffect(Unit) { vm.cargarRegistrados() } // códigos ya usados, para no repetirlos
    LaunchedEffect(ui.guardado, ui.eliminado) { if (ui.guardado || ui.eliminado) onVolver() }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("¿Eliminar ${ui.codigo}?") },
            text = { Text("Se borrará del inventario del colegio y se cancelarán sus reservas pendientes. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { confirmarEliminar = false; vm.eliminar() }) { Text("Sí, eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } }
        )
    }

    PantallaBase(if (equipoId != null) "Editar equipo" else "Nuevo equipo", onVolver) { padding ->
        if (ui.cargando) {
            Cargando()
            return@PantallaBase
        }
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- Tipo: grilla de íconos grandes ----------
            Seccion {
                TituloSeccion("¿Qué tipo de equipo es?", numero = 1)
                TIPOS_EQUIPO.chunked(4).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fila.forEach { tipo ->
                            OpcionTipo(
                                tipo = tipo,
                                seleccionado = ui.tipo == tipo,
                                onClick = { vm.onTipo(tipo) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            // ---------- Datos ----------
            Seccion {
                TituloSeccion("Datos del equipo", numero = 2)
                CampoCodigo(ui, vm)
                OutlinedTextField(
                    value = ui.marca,
                    onValueChange = vm::onMarca,
                    label = { Text("Marca") },
                    singleLine = true,
                    isError = ui.errorMarca != null,
                    supportingText = { ui.errorMarca?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ui.ubicacion,
                    onValueChange = vm::onUbicacion,
                    label = { Text("Ubicación (opcional, ej: Biblioteca CRA)") },
                    leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ---------- Vista previa ----------
            Text("Así se verá en el inventario", style = MaterialTheme.typography.labelLarge)
            TarjetaEquipo(
                equipo = Equipo(
                    codigoInterno = ui.codigo.trim().uppercase().ifBlank { "CÓDIGO" },
                    tipo = ui.tipo,
                    marca = ui.marca.trim().ifBlank { "Marca" },
                    estado = ui.estado,
                    ubicacion = ui.ubicacion.trim().ifBlank { null }
                )
            )

            MensajeError(ui.error)
            Button(
                onClick = vm::guardar,
                enabled = !ui.guardando,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    when {
                        ui.guardando -> "Guardando..."
                        ui.editando -> "Guardar cambios"
                        else -> "Guardar equipo"
                    }
                )
            }
            if (ui.editando) {
                OutlinedButton(
                    onClick = { confirmarEliminar = true },
                    enabled = !ui.guardando,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Text("  Eliminar equipo")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Botón cuadrado con el ícono y el nombre del tipo. */
@Composable
private fun OpcionTipo(tipo: String, seleccionado: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionado) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = if (seleccionado) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconoEquipo(tipo, tamano = 40.dp)
            Text(tipo, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

/**
 * Código interno con menú desplegable: muestra el siguiente código libre del tipo elegido
 * y los códigos ya registrados. Si se escribe uno repetido, se marca en rojo al instante.
 */
@Composable
private fun CampoCodigo(ui: EquipoFormUi, vm: EquipoFormViewModel) {
    var abierto by remember { mutableStateOf(false) }
    val duplicado = ui.codigoDuplicado
    val mensaje = if (duplicado != null) {
        "${duplicado.codigoInterno} ya está registrado (${duplicado.tipo} ${duplicado.marca})"
    } else {
        ui.errorCodigo ?: "Siguiente código libre para ${ui.tipo}: ${ui.codigoSugerido}"
    }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = ui.codigo,
            onValueChange = { vm.onCodigo(it); abierto = true },
            label = { Text("Código interno (ej: NTB-004)") },
            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            singleLine = true,
            isError = duplicado != null || ui.errorCodigo != null,
            supportingText = { Text(mensaje) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                text = { Text("Usar el siguiente libre: ${ui.codigoSugerido}") },
                onClick = {
                    vm.usarCodigoSugerido()
                    abierto = false
                },
                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
            )
            HorizontalDivider()
            val registrados = ui.codigosDelTipo
            Text(
                if (registrados.isEmpty()) "Aún no hay códigos ${prefijoCodigo(ui.tipo)}-… registrados"
                else "Ya registrados (${registrados.size}):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            registrados.forEach { e ->
                val esteMismo = e.id == ui.editandoId
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = "Código ocupado") },
                    text = {
                        Text(
                            "${e.codigoInterno} · ${e.marca}" + if (esteMismo) " (este equipo)" else "",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {},
                    enabled = false,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
    if (duplicado != null || ui.codigo.isBlank()) {
        AssistChip(
            onClick = vm::usarCodigoSugerido,
            label = { Text("Usar ${ui.codigoSugerido}") },
            leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
    }
}
