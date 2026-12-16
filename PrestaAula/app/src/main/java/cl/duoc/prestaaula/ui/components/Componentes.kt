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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.BloquesHorarios
import cl.duoc.prestaaula.model.Disponibilidad
import cl.duoc.prestaaula.model.EstadoDevolucion
import cl.duoc.prestaaula.model.EstadoEquipo
import cl.duoc.prestaaula.model.EstadoPrestamo
import cl.duoc.prestaaula.model.Formatos
import cl.duoc.prestaaula.model.PrestamoDetalle
import cl.duoc.prestaaula.repository.Conectividad

// ---------- Colores semánticos (se ajustan solos al tema claro u oscuro) ----------

/** true cuando el tema activo es oscuro (según la superficie del tema). */
val esTemaOscuro: Boolean
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

val VerdeOk: Color
    @Composable @ReadOnlyComposable get() = if (esTemaOscuro) Color(0xFFBFC98F) else Color(0xFF5E6B2F)
val RojoError: Color
    @Composable @ReadOnlyComposable get() = if (esTemaOscuro) Color(0xFFF2A69D) else Color(0xFFA8322A)
val AmbarAviso: Color
    @Composable @ReadOnlyComposable get() = if (esTemaOscuro) Color(0xFFF0BE7A) else Color(0xFF9A5B13)
val GrisNeutro: Color
    @Composable @ReadOnlyComposable get() = if (esTemaOscuro) Color(0xFFC9BDB2) else Color(0xFF6E6259)
val AzulInfo: Color
    @Composable @ReadOnlyComposable get() = if (esTemaOscuro) Color(0xFFB7C6D4) else Color(0xFF4A6075)

@Composable @ReadOnlyComposable
fun colorDisponibilidad(d: Disponibilidad) = when (d) {
    Disponibilidad.LIBRE -> VerdeOk
    Disponibilidad.OCUPADO -> RojoError
    Disponibilidad.EN_MANTENCION -> AmbarAviso
}

@Composable @ReadOnlyComposable
fun colorEstadoEquipo(e: EstadoEquipo) = when (e) {
    EstadoEquipo.DISPONIBLE -> VerdeOk
    EstadoEquipo.PRESTADO -> RojoError
    EstadoEquipo.EN_MANTENCION -> AmbarAviso
}

@Composable @ReadOnlyComposable
fun colorEstadoPrestamo(e: EstadoPrestamo) = when (e) {
    EstadoPrestamo.RESERVADO -> AzulInfo
    EstadoPrestamo.RETIRADO -> AmbarAviso
    EstadoPrestamo.DEVUELTO -> VerdeOk
    EstadoPrestamo.CANCELADO -> GrisNeutro
}

@Composable @ReadOnlyComposable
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
            TopAppBar(
                title = { Text(titulo, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    if (onVolver != null) {
                        IconButton(onClick = onVolver) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = acciones,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
            AvisoSinConexion()
            }
        },
        floatingActionButton = fab,
        content = content
    )
}

/**
 * Franja visible en todas las pantallas cuando no hay conexión con los microservicios.
 * La app sigue mostrando la copia guardada en Room (no se cae ni queda en blanco).
 */
@Composable
fun AvisoSinConexion() {
    val enLinea by Conectividad.enLinea.collectAsState()
    if (enLinea) return
    Surface(color = AmbarAviso.copy(alpha = 0.18f), modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = AmbarAviso)
            Spacer(Modifier.width(10.dp))
            Text(
                "Sin conexión con el servidor. Estás viendo los datos guardados; " +
                    "para guardar cambios necesitas conexión.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** Título de una sección; con número, sirve para guiar un formulario paso a paso. */
@Composable
fun TituloSeccion(texto: String, numero: Int? = null, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (numero != null) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "$numero",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
        }
        Text(texto, style = MaterialTheme.typography.titleMedium)
    }
}

/** Contenedor de una sección de formulario (fondo suave y bordes redondeados). */
@Composable
fun Seccion(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

// ---------- Mensajes ----------

/** Aviso con ícono y fondo de color (información, advertencia o éxito). */
@Composable
fun Aviso(texto: String, color: Color, icono: ImageVector = Icons.Filled.Info, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = color.copy(alpha = 0.12f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(texto, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun MensajeError(texto: String?) {
    if (texto != null) Aviso(texto, MaterialTheme.colorScheme.error, Icons.Filled.Warning)
}

@Composable
fun MensajeExito(texto: String?) {
    if (texto != null) Aviso(texto, VerdeOk, Icons.Filled.CheckCircle)
}

@Composable
fun Cargando() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/** Mensaje amable cuando una lista está vacía, con ícono grande. */
@Composable
fun EstadoVacio(icono: ImageVector, titulo: String, detalle: String? = null) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(56.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (detalle != null) {
            Text(
                detalle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Etiqueta tipo "píldora" para estados: Disponible, Prestado, etc. */
@Composable
fun Etiqueta(texto: String, color: Color, icono: ImageVector? = null) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icono != null) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(texto, color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Fila con ícono pequeño y texto, para datos de una tarjeta (fecha, curso, docente). */
@Composable
fun DatoConIcono(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

// ---------- Bloques horarios ----------

/** Fila de chips con los bloques horarios; el seleccionado queda marcado. */
@Composable
fun SelectorBloques(titulo: String, seleccionado: Int, onSeleccion: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BloquesHorarios.todos.forEachIndexed { i, b ->
                FilterChip(
                    selected = i == seleccionado,
                    onClick = { onSeleccion(i) },
                    label = { Text("${b.numero}° ${b.inicio.format(Formatos.HORA)}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}

// ---------- Préstamos ----------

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
    /** Si se entrega, la tarjeta muestra el botón "Ver foto" cuando la devolución tiene foto. */
    onVerFoto: (() -> Unit)? = null,
    acciones: @Composable ColumnScope.() -> Unit = {}
) {
    val p = d.prestamo
    val tipo = d.equipoTipo.ifBlank { d.equipoDescripcion }
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconoEquipo(tipo, tamano = 44.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    d.equipoDescripcion,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Etiqueta(p.estado.etiqueta, colorEstadoPrestamo(p.estado))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DatoConIcono(Icons.Filled.DateRange, p.inicio.format(Formatos.FECHA_LARGA).replaceFirstChar { it.uppercase() })
                DatoConIcono(Icons.Filled.Schedule, "${p.inicio.format(Formatos.HORA)} – ${p.fin.format(Formatos.HORA)}")
                DatoConIcono(Icons.Filled.School, "Curso ${p.curso}")
                if (mostrarDocente) DatoConIcono(Icons.Filled.Person, d.docenteNombre)
            }
            val historial = listOfNotNull(
                p.retiro?.let { "Entregado: ${it.format(Formatos.FECHA_HORA)}" },
                p.confirmacionRetiroDocente?.let { "Retiro confirmado por docente: ${it.format(Formatos.FECHA_HORA)}" },
                p.confirmacionDevolucionDocente?.let { "Devolución confirmada por docente: ${it.format(Formatos.FECHA_HORA)}" },
                p.devolucion?.let { "Recibido por CRA: ${it.format(Formatos.FECHA_HORA)}" }
            )
            if (historial.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                historial.forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            p.estadoDevolucion?.let { Etiqueta("Al devolver: ${it.etiqueta}", colorEstadoDevolucion(it)) }
            if (p.observaciones.isNotBlank()) {
                Text("Observaciones: ${p.observaciones}", style = MaterialTheme.typography.bodySmall)
            }
            if (p.tieneFoto) {
                if (onVerFoto != null) {
                    TextButton(onClick = onVerFoto) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  Ver foto de la devolución")
                    }
                } else {
                    Etiqueta("Con foto de la devolución", AzulInfo, Icons.Filled.PhotoCamera)
                }
            }
            acciones()
        }
    }
}
