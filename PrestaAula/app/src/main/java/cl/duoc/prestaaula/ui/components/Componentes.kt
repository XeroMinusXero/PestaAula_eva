@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.Disponibilidad
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.model.PrestamoDetalle

// ---------- Colores semánticos ----------

val VerdeOk = Color(0xFF2E7D32)
val RojoError = Color(0xFFC62828)
val AmbarAviso = Color(0xFFB26A00)
val GrisNeutro = Color(0xFF607D8B)

fun colorDisponibilidad(d: Disponibilidad) = when (d) {
    Disponibilidad.LIBRE -> VerdeOk
    Disponibilidad.OCUPADO -> RojoError
    Disponibilidad.EN_MANTENCION -> AmbarAviso
}

fun colorEstadoEquipo(e: EstadoEquipo) = when (e) {
    EstadoEquipo.DISPONIBLE -> VerdeOk
    EstadoEquipo.PRESTADO -> RojoError
    EstadoEquipo.EN_MANTENCION -> AmbarAviso
}

fun colorEstadoPrestamo(e: EstadoPrestamo) = when (e) {
    EstadoPrestamo.RESERVADO -> AmbarAviso
    EstadoPrestamo.RETIRADO -> RojoError
    EstadoPrestamo.DEVUELTO -> VerdeOk
    EstadoPrestamo.CANCELADO -> GrisNeutro
}

fun colorEstadoDevolucion(e: EstadoDevolucion) = when (e) {
    EstadoDevolucion.BUEN_ESTADO -> VerdeOk
    EstadoDevolucion.CON_DETALLES -> AmbarAviso
    EstadoDevolucion.DANADO -> RojoError
}

// ---------- Estructura de pantalla ----------

@Composable
fun PantallaBase(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {},
    fab: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    if (onVolver != null) {
                        IconButton(onClick = onVolver) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = acciones
            )
        },
        floatingActionButton = fab,
        content = content
    )
}

// ---------- Componentes pequeños ----------

@Composable
fun MensajeError(texto: String?) {
    if (texto != null) {
        Text(texto, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Cargando() {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun Etiqueta(texto: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        Text(
            texto,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Fila de chips con los bloques horarios; el seleccionado queda marcado. */
@Composable
fun SelectorBloques(titulo: String, seleccionado: Int, onSeleccion: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelLarge)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BloquesHorarios.todos.forEachIndexed { i, b ->
                FilterChip(
                    selected = i == seleccionado,
                    onClick = { onSeleccion(i) },
                    label = { Text("${b.numero}° ${b.inicio.format(Formatos.HORA)}") }
                )
            }
        }
    }
}

@Composable
fun FotoEquipo(ruta: String, altura: Dp = 160.dp) {
    val imagen = remember(ruta) { BitmapFactory.decodeFile(ruta)?.asImageBitmap() }
    if (imagen != null) {
        Image(
            bitmap = imagen,
            contentDescription = "Foto del estado del equipo",
            modifier = Modifier.fillMaxWidth().height(altura),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun TarjetaPrestamo(
    d: PrestamoDetalle,
    mostrarDocente: Boolean,
    modifier: Modifier = Modifier,
    acciones: @Composable ColumnScope.() -> Unit = {}
) {
    val p = d.prestamo
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    d.equipoDescripcion,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Etiqueta(p.estado.etiqueta, colorEstadoPrestamo(p.estado))
            }
            Text(
                "${p.inicio.format(Formatos.FECHA)}  ${p.inicio.format(Formatos.HORA)} – ${p.fin.format(Formatos.HORA)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text("Curso: ${p.curso}", style = MaterialTheme.typography.bodyMedium)
            if (mostrarDocente) Text("Docente: ${d.docenteNombre}", style = MaterialTheme.typography.bodyMedium)
            p.retiro?.let { Text("Retirado: ${it.format(Formatos.FECHA_HORA)}", style = MaterialTheme.typography.bodySmall) }
            p.devolucion?.let { Text("Devuelto: ${it.format(Formatos.FECHA_HORA)}", style = MaterialTheme.typography.bodySmall) }
            p.confirmacionRetiroDocente?.let {
                Text("Retiro confirmado por docente: ${it.format(Formatos.FECHA_HORA)}", style = MaterialTheme.typography.bodySmall)
            }
            p.confirmacionDevolucionDocente?.let {
                Text("Devolución confirmada por docente: ${it.format(Formatos.FECHA_HORA)}", style = MaterialTheme.typography.bodySmall)
            }
            p.estadoDevolucion?.let { Etiqueta("Al devolver: ${it.etiqueta}", colorEstadoDevolucion(it)) }
            if (p.observaciones.isNotBlank()) {
                Text("Observaciones: ${p.observaciones}", style = MaterialTheme.typography.bodySmall)
            }
            p.fotoPath?.let { FotoEquipo(it, 120.dp) }
            acciones()
        }
    }
}
