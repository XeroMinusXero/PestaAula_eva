@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EstadoRemoto
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.inferirTipo
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.GrisNeutro
import cl.duoc.prestaaula.ui.components.IconoEquipo
import cl.duoc.prestaaula.ui.components.LineaUbicacion
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.Seccion
import cl.duoc.prestaaula.ui.components.colorEstadoEquipo
import cl.duoc.prestaaula.viewmodel.EquiposPracticaViewModel

/** Texto para la ubicación: nunca se muestra "null" al usuario. */
fun EquipoPracticaDto.ubicacionVisible() = ubicacion ?: "Ubicación sin informar"

private fun EquipoPracticaDto.tipoVisible() = tipo ?: inferirTipo(nombre)

private fun EquipoPracticaDto.estadoEquipo(): EstadoEquipo? =
    estado?.let { e -> EstadoEquipo.entries.firstOrNull { it.name == e } }

/**
 * Catálogo institucional: todos los equipos del colegio en una sola lista, con la búsqueda
 * de la API del profesor (texto y "solo disponibles") y detalle por id.
 */
@Composable
fun CatalogoPracticaScreen(
    vm: EquiposPracticaViewModel,
    onEquipoClick: (Long) -> Unit,
    onVolver: () -> Unit
) {
    val estado by vm.lista.collectAsState()
    var texto by rememberSaveable { mutableStateOf("") }
    var soloDisponibles by rememberSaveable { mutableStateOf(false) }

    // Carga inicial una sola vez (no en cada recomposición).
    LaunchedEffect(vm) { if (vm.lista.value == EstadoRemoto.Inicio) vm.cargarLista() }

    PantallaBase(
        titulo = "Catálogo institucional",
        onVolver = onVolver,
        acciones = {
            IconButton(onClick = { vm.buscar(texto, soloDisponibles) }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            item {
                Seccion {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        label = { Text("Buscar equipo (nombre, código o sala)") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (texto.isNotEmpty()) {
                                IconButton(onClick = { texto = ""; vm.buscar("", soloDisponibles) }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { vm.buscar(texto, soloDisponibles) }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = soloDisponibles,
                            onClick = { soloDisponibles = !soloDisponibles; vm.buscar(texto, soloDisponibles) },
                            label = { Text("Solo disponibles") },
                            leadingIcon = if (soloDisponibles) {
                                { Icon(Icons.Filled.CheckCircle, contentDescription = null) }
                            } else null
                        )
                        Spacer(Modifier.weight(1f))
                        Button(onClick = { vm.buscar(texto, soloDisponibles) }) { Text("Buscar") }
                    }
                }
            }

            when (val e = estado) {
                EstadoRemoto.Inicio, EstadoRemoto.Cargando -> item { Cargando() }
                EstadoRemoto.Vacio -> item {
                    EstadoVacio(Icons.Filled.Search, "Sin resultados", "Ningún equipo coincide con la búsqueda.")
                }
                is EstadoRemoto.Error -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EstadoVacio(Icons.Filled.CloudOff, "No se pudo cargar el catálogo", e.mensaje)
                        Button(onClick = { vm.buscar(texto, soloDisponibles) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Reintentar")
                        }
                    }
                }
                is EstadoRemoto.Datos -> {
                    item {
                        Text(
                            "${e.valor.size} equipos · ${e.valor.count { it.disponible }} disponibles",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(e.valor, key = { it.id }) { equipo ->
                        TarjetaCatalogo(equipo, onClick = { onEquipoClick(equipo.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaCatalogo(equipo: EquipoPracticaDto, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoEquipo(equipo.tipoVisible())
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(equipo.nombre, style = MaterialTheme.typography.titleMedium)
                Text(
                    listOfNotNull(equipo.tipoVisible(), equipo.codigo).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LineaUbicacion(equipo.ubicacion)
            }
            Spacer(Modifier.width(8.dp))
            EtiquetaEstadoCatalogo(equipo)
        }
    }
}

@Composable
private fun EtiquetaEstadoCatalogo(equipo: EquipoPracticaDto) {
    val estado = equipo.estadoEquipo()
    when {
        estado != null -> Etiqueta(estado.etiqueta, colorEstadoEquipo(estado))
        equipo.disponible -> Etiqueta("Disponible", colorEstadoEquipo(EstadoEquipo.DISPONIBLE))
        else -> Etiqueta("No disponible", GrisNeutro)
    }
}

/** Detalle: consulta GET equipos/{id} con el id de la tarjeta pulsada. */
@Composable
fun DetallePracticaScreen(
    vm: EquiposPracticaViewModel,
    idEquipo: Long,
    /** CRA, UTP y Finanzas pueden abrir el historial; null para el docente. */
    onHistorial: ((Long) -> Unit)?,
    onVolver: () -> Unit
) {
    val estado by vm.detalle.collectAsState()
    LaunchedEffect(idEquipo) { vm.abrirDetalle(idEquipo) }

    PantallaBase("Equipo del catálogo", onVolver) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (val e = estado) {
                EstadoRemoto.Inicio, EstadoRemoto.Cargando -> Cargando()
                EstadoRemoto.Vacio -> EstadoVacio(Icons.Filled.Search, "Sin datos")
                is EstadoRemoto.Error -> {
                    EstadoVacio(Icons.Filled.CloudOff, "No se pudo cargar el equipo", e.mensaje)
                    Button(onClick = { vm.abrirDetalle(idEquipo) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Reintentar")
                    }
                }
                is EstadoRemoto.Datos -> {
                    val equipo = e.valor
                    Seccion {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconoEquipo(equipo.tipoVisible(), tamano = 72.dp)
                            Spacer(Modifier.width(16.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(equipo.nombre, style = MaterialTheme.typography.headlineSmall)
                                EtiquetaEstadoCatalogo(equipo)
                            }
                        }
                        Text("Tipo: ${equipo.tipoVisible()}", style = MaterialTheme.typography.bodyLarge)
                        equipo.codigo?.let { Text("Código interno: $it", style = MaterialTheme.typography.bodyLarge) }
                        LineaUbicacion(equipo.ubicacion)
                    }
                    if (onHistorial != null) {
                        OutlinedButton(onClick = { onHistorial(equipo.id) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Ver historial de préstamos")
                        }
                    }
                }
            }
        }
    }
}
