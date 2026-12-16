@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.ui.components.Cargando
import cl.duoc.prestaaula.ui.components.DatoConIcono
import cl.duoc.prestaaula.ui.components.MensajeError
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.components.Seccion
import cl.duoc.prestaaula.ui.components.TituloSeccion
import cl.duoc.prestaaula.viewmodel.PerfilViewModel

private val DIAS_CORTOS = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

/**
 * "Mi perfil": solo los datos de quien tiene la sesión abierta. Si es docente, además
 * su horario y el resumen de sus propias reservas. Se lee de la copia local, así que
 * también funciona sin conexión.
 */
@Composable
fun PerfilScreen(
    usuario: Usuario,
    vm: PerfilViewModel,
    onEditarHorario: () -> Unit,
    onVerReservas: () -> Unit,
    onCerrarSesion: () -> Unit,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    LaunchedEffect(usuario.id) { vm.cargar(usuario) }

    PantallaBase("Mi perfil", onVolver) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Encabezado con iniciales
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(80.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                iniciales(usuario.nombre),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Text(usuario.nombre, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(usuario.rol.etiqueta, style = MaterialTheme.typography.bodyLarge)
                }
            }

            Seccion {
                TituloSeccion("Datos de la cuenta")
                DatoConIcono(Icons.Filled.Email, usuario.correo)
                DatoConIcono(Icons.Filled.Badge, "Rol: ${usuario.rol.etiqueta}")
                DatoConIcono(Icons.Filled.PhoneAndroid, "Sesión guardada en este teléfono")
            }

            if (usuario.rol == Rol.DOCENTE) {
                MensajeError(ui.error)
                if (ui.cargando && ui.reservas.isEmpty()) Cargando()

                // Resumen de SUS reservas
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Indicador("Activas", ui.activas, Modifier.weight(1f).fillMaxHeight())
                    Indicador("Devueltas", ui.devueltas, Modifier.weight(1f).fillMaxHeight())
                    Indicador("Bloques/semana", ui.bloquesSemana, Modifier.weight(1f).fillMaxHeight())
                }

                Seccion {
                    TituloSeccion("Próxima reserva")
                    val proxima = ui.proxima
                    if (proxima == null) {
                        Text("No tienes reservas pendientes.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        DatoConIcono(Icons.Filled.Event, proxima.equipoDescripcion)
                        DatoConIcono(
                            Icons.Filled.Schedule,
                            "${proxima.prestamo.inicio.format(Formatos.FECHA)} · " +
                                "${proxima.prestamo.inicio.format(Formatos.HORA)}–${proxima.prestamo.fin.format(Formatos.HORA)} · " +
                                proxima.prestamo.curso
                        )
                    }
                    TextButton(onClick = onVerReservas) { Text("Ver mis reservas") }
                }

                Seccion {
                    TituloSeccion("Mi horario")
                    if (ui.horario.isEmpty()) {
                        Text(
                            "Aún no registras bloques. Sin horario no puedes reservar.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        (1..5).forEach { dia ->
                            val bloques = ui.horario[dia].orEmpty()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(DIAS_CORTOS[dia - 1], style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(44.dp))
                                Text(
                                    if (bloques.isEmpty()) "Sin clases"
                                    else "${bloques.size} bloques (${bloques.sorted().joinToString { "${it + 1}°" }})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    TextButton(onClick = onEditarHorario) { Text("Editar mi horario") }
                }
            }

            OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Indicador(titulo: String, valor: Int, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$valor", style = MaterialTheme.typography.headlineSmall)
            Text(titulo, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

/** "Carlos Rojas" -> "CR". */
private fun iniciales(nombre: String): String =
    nombre.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
