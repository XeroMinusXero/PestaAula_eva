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
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.ui.components.AmbarAviso
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.GrisNeutro
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.SelectorBloques
import cl.duoc.prestaaula.ui.components.VerdeOk
import cl.duoc.prestaaula.viewmodel.ReservasRemotasViewModel
import cl.duoc.prestaaula.ui.components.SelectorFecha

/** Reservas guardadas en ms-reservas. Antes de reservar se consulta la API externa de feriados. */
@Composable
fun ReservasRemotasScreen(vm: ReservasRemotasViewModel, correoDocente: String, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(correoDocente) { vm.cargar(correoDocente) }

    val desde = BloquesHorarios.todos[ui.bloqueDesde]
    val hasta = BloquesHorarios.todos[ui.bloqueHasta]
    val codigoPorId = ui.equipos.associate { it.id to it.codigoInterno }

    PantallaBase(
        titulo = "Reservas en servidor",
        onVolver = onVolver,
        acciones = { TextButton(onClick = { vm.cargar(correoDocente) }) { Text("Recargar") } }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Equipo", style = MaterialTheme.typography.labelLarge)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ui.equipos.filter { it.estado == EstadoEquipo.DISPONIBLE }.forEach { e ->
                            FilterChip(
                                selected = ui.equipoId == e.id,
                                onClick = { vm.elegirEquipo(e.id) },
                                label = { Text(e.codigoInterno) }
                            )
                        }
                    }

                    SelectorFecha(ui.fechaTexto, vm::onFecha)

                    SelectorBloques("Bloque inicial", ui.bloqueDesde, vm::elegirDesde)
                    SelectorBloques("Bloque final", ui.bloqueHasta, vm::elegirHasta)
                    Text(
                        "Horario: ${desde.inicio.format(Formatos.HORA)} – ${hasta.fin.format(Formatos.HORA)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = ui.curso,
                        onValueChange = vm::onCurso,
                        label = { Text("Curso (ej: 5°A)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MensajeError(ui.error)
                    ui.aviso?.let { Text(it, color = AmbarAviso, style = MaterialTheme.typography.bodyMedium) }
                    ui.mensaje?.let { Text(it, color = VerdeOk, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = { vm.reservar(correoDocente) },
                        enabled = !ui.guardando,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (ui.guardando) "Reservando..." else "Reservar en servidor")
                    }
                    if (ui.cargando) Cargando()
                    Text("Mis reservas en el servidor", style = MaterialTheme.typography.titleMedium)
                    if (ui.reservas.isEmpty() && !ui.cargando) {
                        Text("Aún no tienes reservas guardadas en el servidor.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(ui.reservas, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                codigoPorId[r.equipoId] ?: "Equipo ${r.equipoId}",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (r.cancelada) Etiqueta("Cancelada", GrisNeutro) else Etiqueta("Reservada", AmbarAviso)
                        }
                        Text(
                            "${r.inicio.format(Formatos.FECHA)}  ${r.inicio.format(Formatos.HORA)} – ${r.fin.format(Formatos.HORA)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text("Curso: ${r.curso}", style = MaterialTheme.typography.bodyMedium)
                        if (!r.cancelada) {
                            TextButton(onClick = { vm.cancelar(r.id, correoDocente) }) { Text("Cancelar reserva") }
                        }
                    }
                }
            }
        }
    }
}
