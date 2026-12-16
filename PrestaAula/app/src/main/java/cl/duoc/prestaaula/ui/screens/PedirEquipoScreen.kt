@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.CURSOS
import cl.duoc.prestaaula.model.Disponibilidad
import cl.duoc.prestaaula.model.EquipoDisponibilidad
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.nombreCurso
import cl.duoc.prestaaula.ui.components.AmbarAviso
import cl.duoc.prestaaula.ui.components.Aviso
import cl.duoc.prestaaula.ui.components.CampoFecha
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.DatoConIcono
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.EstadoVacio
import cl.duoc.prestaaula.ui.components.IconoEquipo
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.Seccion
import cl.duoc.prestaaula.ui.components.SelectorBloques
import cl.duoc.prestaaula.ui.components.TarjetaEquipo
import cl.duoc.prestaaula.ui.components.TituloSeccion
import cl.duoc.prestaaula.ui.components.VerdeOk
import cl.duoc.prestaaula.ui.components.colorDisponibilidad
import cl.duoc.prestaaula.ui.components.iconoEquipo
import cl.duoc.prestaaula.viewmodel.PedirEquipoViewModel

/**
 * Pedir un equipo en una sola pantalla, con búsqueda en cascada:
 * 1) tipo (chips) y buscador con menú desplegable -> equipo, 2) fecha (calendario) y bloques,
 * 3) curso (menú con 1°A a 8°C) y confirmar.
 */
@Composable
fun PedirEquipoScreen(
    vm: PedirEquipoViewModel,
    docenteId: Long,
    onVerReservas: () -> Unit,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }

    PantallaBase("Pedir equipo", onVolver) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Confirmación de la última reserva
            ui.reservaConfirmada?.let { texto ->
                Seccion {
                    Aviso(texto, VerdeOk, Icons.Filled.CheckCircle)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onVerReservas) { Text("Ver mis reservas") }
                        OutlinedButton(onClick = onVolver) { Text("Volver al inicio") }
                    }
                }
            }

            // ---------- Paso 1: ¿qué equipo? ----------
            Seccion {
                TituloSeccion("¿Qué equipo necesitas?", numero = 1)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = ui.tipo == null,
                        onClick = { vm.elegirTipo(null) },
                        label = { Text("Todos") }
                    )
                    ui.tipos.forEach { tipo ->
                        FilterChip(
                            selected = ui.tipo == tipo,
                            onClick = { vm.elegirTipo(tipo) },
                            label = { Text(tipo) },
                            leadingIcon = { Icon(iconoEquipo(tipo), contentDescription = null, modifier = Modifier.size(18.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }

                val elegido = ui.elegido
                if (elegido != null) {
                    // Equipo ya elegido: se muestra resumido, con opción de cambiarlo.
                    TarjetaEquipo(
                        equipo = elegido.equipo,
                        seleccionada = true,
                        etiqueta = { EtiquetaDisponibilidad(elegido) }
                    ) {
                        if (elegido.estado != Disponibilidad.LIBRE) {
                            Aviso(
                                "No está disponible en el nuevo horario. Cambia el horario o elige otro equipo.",
                                AmbarAviso, Icons.Filled.Warning
                            )
                        }
                        TextButton(onClick = vm::quitarEquipo) { Text("Cambiar equipo") }
                    }
                } else {
                    BuscadorEquipos(
                        busqueda = ui.busqueda,
                        resultados = ui.resultados,
                        onBusqueda = vm::onBusqueda,
                        onElegir = vm::elegirEquipo
                    )
                    if (ui.cargando && ui.equipos.isEmpty()) Cargando()
                    if (!ui.cargando && ui.resultados.isEmpty()) {
                        EstadoVacio(Icons.Filled.Search, "Sin resultados", "Prueba con otro tipo o con otra palabra.")
                    } else if (ui.resultados.isNotEmpty()) {
                        Text(
                            "${ui.libres} disponibles de ${ui.resultados.size} · abre la lista para elegir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ---------- Paso 2: ¿cuándo? ----------
            Seccion {
                TituloSeccion("¿Cuándo lo necesitas?", numero = 2)
                CampoFecha(ui.fecha, vm::elegirFecha)
                ui.feriado?.let {
                    Aviso("Es feriado: ${it.nombre}. Ese día no hay clases, elige otra fecha.", AmbarAviso, Icons.Filled.Event)
                }
                ui.avisoFeriado?.let { Aviso(it, AmbarAviso, Icons.Filled.Warning) }
                SelectorBloques("Desde el bloque", ui.bloqueDesde, vm::elegirDesde)
                SelectorBloques("Hasta el bloque", ui.bloqueHasta, vm::elegirHasta)
                DatoConIcono(Icons.Filled.Schedule, "Horario: ${ui.horario}")
            }

            // ---------- Paso 3: curso y confirmar ----------
            Seccion {
                TituloSeccion("¿Para qué curso?", numero = 3)
                SelectorCurso(ui.curso, ui.errorCurso, vm::onCurso)
                MensajeError(ui.error)
                Button(
                    onClick = { vm.confirmar(docenteId) },
                    enabled = !ui.guardando,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(if (ui.guardando) "Reservando..." else "Confirmar reserva")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EtiquetaDisponibilidad(item: EquipoDisponibilidad) {
    val texto = when (item.estadoPrestamo) {
        EstadoPrestamo.RESERVADO -> "Reservado"
        EstadoPrestamo.RETIRADO -> "Prestado"
        else -> if (item.estado == Disponibilidad.LIBRE) "Disponible" else item.estado.etiqueta
    }
    Etiqueta(texto, colorDisponibilidad(item.estado))
}

private fun detalleOcupado(item: EquipoDisponibilidad): String? = when {
    item.estado == Disponibilidad.EN_MANTENCION -> "En mantención: no se puede pedir por ahora."
    item.estado == Disponibilidad.OCUPADO && item.docenteResponsable != null ->
        "Ocupado en ese horario por ${item.docenteResponsable}."
    item.estado == Disponibilidad.OCUPADO -> "Ocupado en ese horario."
    else -> null
}

/**
 * Buscador con menú desplegable: el docente escribe (código, marca o sala) y elige de la lista,
 * sin tener que bajar por todas las tarjetas. El filtro lo resuelve el buscador del catálogo
 * (ms-equipos, contrato de la API del profesor) y, sin conexión, la copia local.
 */
@Composable
private fun BuscadorEquipos(
    busqueda: String,
    resultados: List<EquipoDisponibilidad>,
    onBusqueda: (String) -> Unit,
    onElegir: (Long) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { onBusqueda(it); abierto = true },
            label = { Text("Buscar equipo (código, marca o sala)") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                Row {
                    if (busqueda.isNotEmpty()) {
                        IconButton(onClick = { onBusqueda("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                        }
                    }
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto)
                }
            },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = abierto && resultados.isNotEmpty(),
            onDismissRequest = { abierto = false }
        ) {
            resultados.forEach { item ->
                val libre = item.estado == Disponibilidad.LIBRE
                DropdownMenuItem(
                    leadingIcon = { IconoEquipo(item.equipo.tipo, tamano = 36.dp) },
                    text = {
                        Column {
                            Text(
                                "${item.equipo.tipo} ${item.equipo.marca} · ${item.equipo.codigoInterno}",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                detalleOcupado(item) ?: (item.equipo.ubicacion ?: "Ubicación sin informar"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    trailingIcon = { EtiquetaDisponibilidad(item) },
                    enabled = libre,
                    onClick = {
                        onElegir(item.equipo.id)
                        abierto = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

/** Menú desplegable con los 24 cursos de básica (1°A a 8°C); no se escribe a mano. */
@Composable
private fun SelectorCurso(curso: String, error: String?, onCurso: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = if (curso.isBlank()) "" else "$curso · ${nombreCurso(curso)}",
            onValueChange = {},
            readOnly = true,
            label = { Text("Curso") },
            placeholder = { Text("Elige el curso") },
            leadingIcon = { Icon(Icons.Filled.School, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            isError = error != null,
            supportingText = { error?.let { Text(it) } },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            CURSOS.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text("$opcion · ${nombreCurso(opcion)}") },
                    leadingIcon = if (opcion == curso) {
                        { Icon(Icons.Filled.CheckCircle, contentDescription = null) }
                    } else null,
                    onClick = {
                        onCurso(opcion)
                        abierto = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
