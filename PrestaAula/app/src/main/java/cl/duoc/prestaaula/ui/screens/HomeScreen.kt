@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.navigation.Rutas
import java.time.LocalDate

private data class OpcionMenu(
    val titulo: String,
    val descripcion: String,
    val ruta: String,
    val icono: ImageVector,
    val destacada: Boolean = false
)

@Composable
fun HomeScreen(usuario: Usuario, onNavegar: (String) -> Unit, onCerrarSesion: () -> Unit) {
    val opciones = when (usuario.rol) {
        Rol.DOCENTE -> listOf(
            OpcionMenu("Pedir equipo", "Busca y reserva un equipo para tu clase", Rutas.PEDIR_EQUIPO, Icons.Filled.AddCircle, destacada = true),
            OpcionMenu("Mis reservas", "Estado de tus reservas y retiros", Rutas.MIS_RESERVAS, Icons.AutoMirrored.Filled.List),
            OpcionMenu("Mi horario", "Bloques en los que tienes clases", Rutas.HORARIO, Icons.Filled.Schedule),
            OpcionMenu("Feriados", "Días sin clases del año", Rutas.FERIADOS, Icons.Filled.Event),
            OpcionMenu("Catálogo institucional", "Todos los equipos del colegio", Rutas.PRACTICA, Icons.Filled.CloudDownload)
        )
        Rol.ENCARGADO_CRA -> listOf(
            OpcionMenu("Préstamos activos", "Registrar entregas y devoluciones", Rutas.PRESTAMOS, Icons.Filled.SwapHoriz, destacada = true),
            OpcionMenu("Inventario", "Equipos del colegio y su estado", Rutas.INVENTARIO, Icons.Filled.Devices),
            OpcionMenu("Disponibilidad", "Qué está libre en cada bloque", Rutas.DISPONIBILIDAD, Icons.Filled.EventAvailable),
            OpcionMenu("Catálogo institucional", "Busca en todo el inventario", Rutas.PRACTICA, Icons.Filled.CloudDownload),
            OpcionMenu("Reportes", "Uso e incidencias por equipo", Rutas.REPORTES, Icons.Filled.Assessment),
            OpcionMenu("Feriados", "Días sin clases del año", Rutas.FERIADOS, Icons.Filled.Event)
        )
        Rol.UTP, Rol.ADMIN_FINANZAS -> listOf(
            OpcionMenu("Reportes", "Uso e incidencias por equipo", Rutas.REPORTES, Icons.Filled.Assessment, destacada = true),
            OpcionMenu("Disponibilidad", "Qué está libre en cada bloque", Rutas.DISPONIBILIDAD, Icons.Filled.EventAvailable),
            OpcionMenu("Feriados", "Días sin clases del año", Rutas.FERIADOS, Icons.Filled.Event)
        )
    }

    PantallaBase(
        titulo = "PrestaAula",
        acciones = {
            TextButton(onClick = onCerrarSesion) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Salir")
            }
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Saludo: al tocarlo se abre "Mi perfil".
            Card(
                onClick = { onNavegar(Rutas.PERFIL) },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            LocalDate.now().format(Formatos.FECHA_LARGA).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text("Hola, ${usuario.nombre.substringBefore(' ')}", style = MaterialTheme.typography.headlineSmall)
                        Text("${usuario.rol.etiqueta} · Ver mi perfil", style = MaterialTheme.typography.bodyMedium)
                    }
                    Icon(Icons.Filled.AccountCircle, contentDescription = "Mi perfil", modifier = Modifier.size(44.dp))
                }
            }

            // Opción principal a lo ancho y el resto en dos columnas.
            opciones.filter { it.destacada }.forEach { op ->
                TarjetaMenu(op, onNavegar, Modifier.fillMaxWidth())
            }
            // IntrinsicSize.Min + fillMaxHeight: las dos tarjetas de cada fila quedan del mismo alto,
            // aunque un título ocupe dos líneas (ej: "Catálogo institucional").
            opciones.filterNot { it.destacada }.chunked(2).forEach { fila ->
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    fila.forEach { op -> TarjetaMenu(op, onNavegar, Modifier.weight(1f).fillMaxHeight()) }
                    if (fila.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TarjetaMenu(op: OpcionMenu, onNavegar: (String) -> Unit, modifier: Modifier) {
    val colores = if (op.destacada) {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    } else {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    }
    Card(onClick = { onNavegar(op.ruta) }, modifier = modifier.heightIn(min = 132.dp), colors = colores) {
        if (op.destacada) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(op.icono, contentDescription = null, modifier = Modifier.size(40.dp))
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(op.titulo, style = MaterialTheme.typography.titleLarge)
                    Text(op.descripcion, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(op.icono, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Text(op.titulo, style = MaterialTheme.typography.titleSmall, maxLines = 2, minLines = 2)
                Text(
                    op.descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
