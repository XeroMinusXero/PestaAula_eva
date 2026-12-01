package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.data.remote.EquipoPracticaDto
import cl.duoc.prestaaula.data.remote.EstadoRemoto
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.Etiqueta
import cl.duoc.prestaaula.ui.components.GrisNeutro
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.VerdeOk
import cl.duoc.prestaaula.viewmodel.EquiposPracticaViewModel

/** Texto para la ubicación: nunca se muestra "null" al usuario. */
fun EquipoPracticaDto.ubicacionVisible() = ubicacion ?: "Ubicación sin informar"

/** Ruta C del taller: catálogo remoto de práctica con lista y búsqueda. */
@Composable
fun CatalogoPracticaScreen(
    vm: EquiposPracticaViewModel,
    onEquipoClick: (Int) -> Unit,
    onVolver: () -> Unit
) {
    val estado by vm.lista.collectAsState()
    var texto by rememberSaveable { mutableStateOf("") }
    var soloDisponibles by rememberSaveable { mutableStateOf(false) }

    // Carga inicial una sola vez (no en cada recomposición).
    LaunchedEffect(vm) { if (vm.lista.value == EstadoRemoto.Inicio) vm.cargarLista() }

    PantallaBase("Catálogo remoto de práctica", onVolver) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text("Nombre a buscar") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = soloDisponibles, onCheckedChange = { soloDisponibles = it })
                Text("Solo disponibles", modifier = Modifier.weight(1f))
                Button(onClick = { vm.buscar(texto, soloDisponibles) }) { Text("Buscar") }
            }
            Text("Fuente: API de práctica EduForal (datos ficticios)", style = MaterialTheme.typography.bodySmall)

            when (val e = estado) {
                EstadoRemoto.Inicio, EstadoRemoto.Cargando -> Cargando()
                EstadoRemoto.Vacio -> Text("Sin resultados", modifier = Modifier.padding(vertical = 16.dp))
                is EstadoRemoto.Error -> Column(Modifier.padding(vertical = 8.dp)) {
                    MensajeError(e.mensaje)
                    Button(onClick = { vm.buscar(texto, soloDisponibles) }) { Text("Reintentar") }
                }
                is EstadoRemoto.Datos -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(e.valor, key = { it.id }) { equipo ->
                        Card(Modifier.fillMaxWidth().clickable { onEquipoClick(equipo.id) }) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(equipo.nombre, style = MaterialTheme.typography.titleSmall)
                                    Text(equipo.ubicacionVisible(), style = MaterialTheme.typography.bodyMedium)
                                }
                                if (equipo.disponible) Etiqueta("Disponible", VerdeOk)
                                else Etiqueta("No disponible", GrisNeutro)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Detalle: consulta GET equipos/{id} con el id de la tarjeta pulsada. */
@Composable
fun DetallePracticaScreen(vm: EquiposPracticaViewModel, idEquipo: Int, onVolver: () -> Unit) {
    val estado by vm.detalle.collectAsState()
    LaunchedEffect(idEquipo) { vm.abrirDetalle(idEquipo) }

    PantallaBase("Equipo remoto #$idEquipo", onVolver) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (val e = estado) {
                EstadoRemoto.Inicio, EstadoRemoto.Cargando -> Cargando()
                EstadoRemoto.Vacio -> Text("Sin datos")
                is EstadoRemoto.Error -> {
                    MensajeError(e.mensaje)
                    Button(onClick = { vm.abrirDetalle(idEquipo) }) { Text("Reintentar") }
                }
                is EstadoRemoto.Datos -> {
                    val equipo = e.valor
                    Text(equipo.nombre, style = MaterialTheme.typography.headlineSmall)
                    Text("Id remoto: ${equipo.id}", style = MaterialTheme.typography.bodyMedium)
                    Text(if (equipo.disponible) "Disponible" else "No disponible", style = MaterialTheme.typography.bodyLarge)
                    Text(equipo.ubicacionVisible(), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Dato de demostración: no indica disponibilidad por fecha ni bloque.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
