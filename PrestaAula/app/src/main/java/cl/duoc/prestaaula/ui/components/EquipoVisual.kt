@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Equipo
import cl.duoc.prestaaula.model.normalizarTexto

/*
 * Representación visual de los equipos: cada tipo tiene un ícono y un color propio,
 * para que el inventario se reconozca de un vistazo y no sea solo una lista de códigos.
 */


private enum class Categoria(val palabras: List<String>, val icono: ImageVector, val claro: Color, val oscuro: Color) {
    NOTEBOOK(listOf("notebook", "laptop", "portatil", "computador"), Icons.Filled.Laptop, Color(0xFF5D4037), Color(0xFFD7B9A5)),
    TABLET(listOf("tablet", "ipad"), Icons.Filled.TabletAndroid, Color(0xFF7B5E57), Color(0xFFD9C0B8)),
    PROYECTOR(listOf("proyector", "datashow", "data show"), Icons.Filled.Slideshow, Color(0xFF9A6B3F), Color(0xFFE8C08F)),
    IMPRESORA(listOf("impresora", "printer", "multifuncional"), Icons.Filled.Print, Color(0xFF5F5A54), Color(0xFFCFC8C0)),
    CABLE(listOf("hdmi", "cable", "adaptador", "alargador"), Icons.Filled.Cable, Color(0xFF6B6B3A), Color(0xFFCFCF9A)),
    PARLANTE(listOf("parlante", "altavoz", "speaker", "bocina"), Icons.Filled.Speaker, Color(0xFF8D4A3A), Color(0xFFE7B2A3)),
    CAMARA(listOf("camara", "webcam", "video"), Icons.Filled.PhotoCamera, Color(0xFF4F5B66), Color(0xFFBFCAD3)),
    AUDIFONOS(listOf("audifono", "headphone", "auricular"), Icons.Filled.Headphones, Color(0xFF8D4A3A), Color(0xFFE7B2A3)),
    MICROFONO(listOf("microfono", "mic"), Icons.Filled.Mic, Color(0xFF8D4A3A), Color(0xFFE7B2A3)),
    MOUSE(listOf("mouse", "raton"), Icons.Filled.Mouse, Color(0xFF5F5A54), Color(0xFFCFC8C0)),
    TECLADO(listOf("teclado", "keyboard"), Icons.Filled.Keyboard, Color(0xFF5F5A54), Color(0xFFCFC8C0)),
    MONITOR(listOf("monitor", "pantalla", "televisor", "tv"), Icons.Filled.DesktopWindows, Color(0xFF5D4037), Color(0xFFD7B9A5)),
    OTRO(emptyList(), Icons.Filled.Devices, Color(0xFF7A6E64), Color(0xFFD0C6BC));

    companion object {
        fun de(texto: String): Categoria {
            val t = normalizarTexto(texto)
            return entries.firstOrNull { c -> c.palabras.any { t.contains(it) } } ?: OTRO
        }
    }
}

/** Ícono que representa al equipo según su tipo o nombre ("Notebook de aula" -> laptop). */
fun iconoEquipo(tipoONombre: String): ImageVector = Categoria.de(tipoONombre).icono

/** Color de la categoría, más claro en tema oscuro para que se lea bien. */
@Composable
@ReadOnlyComposable
fun colorEquipo(tipoONombre: String): Color {
    val c = Categoria.de(tipoONombre)
    return if (esTemaOscuro) c.oscuro else c.claro
}

/** Cuadro redondeado con el ícono del equipo sobre un fondo suave de su color. */
@Composable
fun IconoEquipo(tipoONombre: String, modifier: Modifier = Modifier, tamano: Dp = 48.dp) {
    val color = colorEquipo(tipoONombre)
    Box(
        modifier
            .size(tamano)
            .clip(RoundedCornerShape(tamano / 3.5f))
            .background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconoEquipo(tipoONombre),
            contentDescription = tipoONombre,
            tint = color,
            modifier = Modifier.size(tamano * 0.55f)
        )
    }
}

/** Línea pequeña con ícono de ubicación: "Biblioteca CRA". */
@Composable
fun LineaUbicacion(ubicacion: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            ubicacion ?: "Ubicación sin informar",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tarjeta estándar de un equipo: ícono, código, "Tipo · Marca", ubicación y una etiqueta
 * de estado a la derecha. Debajo se pueden agregar acciones (botones).
 */
@Composable
fun TarjetaEquipo(
    equipo: Equipo,
    modifier: Modifier = Modifier,
    seleccionada: Boolean = false,
    onClick: (() -> Unit)? = null,
    etiqueta: @Composable () -> Unit = {},
    detalle: String? = null,
    acciones: @Composable ColumnScope.() -> Unit = {}
) {
    val colores = if (seleccionada) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val contenido: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoEquipo(equipo.tipo)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${equipo.tipo} ${equipo.marca}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        equipo.codigoInterno,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LineaUbicacion(equipo.ubicacion)
                }
                Spacer(Modifier.width(8.dp))
                etiqueta()
            }
            if (detalle != null) {
                Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            acciones()
        }
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), colors = colores, content = contenido)
    } else {
        Card(modifier = modifier.fillMaxWidth(), colors = colores, content = contenido)
    }
}
