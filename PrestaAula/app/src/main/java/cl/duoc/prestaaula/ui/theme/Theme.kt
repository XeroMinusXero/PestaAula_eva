package cl.duoc.prestaaula.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Paleta de PrestaAula: tonos sobrios entre beige y café oscuro.
 * - Tema claro: fondo beige, botones café oscuro con letras blancas y textos casi negros.
 * - Tema oscuro (invertido): fondo café muy oscuro, botones beige con letras oscuras y textos blancos.
 * El tema se elige automáticamente según la configuración del teléfono.
 */

private val EsquemaClaro = lightColorScheme(
    primary = Color(0xFF4E3629),            // café oscuro
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8D9C4),   // beige
    onPrimaryContainer = Color(0xFF2B1B12),
    secondary = Color(0xFF7A6250),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0E4D3),
    onSecondaryContainer = Color(0xFF2B1B12),
    tertiary = Color(0xFF9A6B3F),           // caramelo
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF5DFC4),
    onTertiaryContainer = Color(0xFF2E1A08),
    background = Color(0xFFF7F1E8),
    onBackground = Color(0xFF1E1813),
    surface = Color(0xFFF7F1E8),
    onSurface = Color(0xFF1E1813),
    surfaceVariant = Color(0xFFEADFD1),
    onSurfaceVariant = Color(0xFF5A4C40),
    surfaceContainerLowest = Color(0xFFFFFCF7),
    surfaceContainerLow = Color(0xFFF2EADF),
    surfaceContainer = Color(0xFFEDE3D6),
    surfaceContainerHigh = Color(0xFFE7DCCD),
    surfaceContainerHighest = Color(0xFFE1D5C5),
    outline = Color(0xFF8A7B6D),
    outlineVariant = Color(0xFFD6C8B7),
    error = Color(0xFFA8322A),
    onError = Color.White,
    errorContainer = Color(0xFFF9DAD5),
    onErrorContainer = Color(0xFF3F0905)
)

private val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFFE3CBA8),            // beige
    onPrimary = Color(0xFF2A1C12),
    primaryContainer = Color(0xFF5A4232),   // café
    onPrimaryContainer = Color(0xFFF5E6D1),
    secondary = Color(0xFFD4C2AE),
    onSecondary = Color(0xFF3A2B1F),
    secondaryContainer = Color(0xFF4A3A2D),
    onSecondaryContainer = Color(0xFFF0E1CF),
    tertiary = Color(0xFFE8B98A),
    onTertiary = Color(0xFF45290F),
    tertiaryContainer = Color(0xFF6A4624),
    onTertiaryContainer = Color(0xFFFBDDC0),
    background = Color(0xFF16110D),
    onBackground = Color(0xFFF3ECE4),
    surface = Color(0xFF16110D),
    onSurface = Color(0xFFF3ECE4),
    surfaceVariant = Color(0xFF4A3F36),
    onSurfaceVariant = Color(0xFFD3C5B6),
    surfaceContainerLowest = Color(0xFF100C09),
    surfaceContainerLow = Color(0xFF1F1813),
    surfaceContainer = Color(0xFF241C16),
    surfaceContainerHigh = Color(0xFF2F261F),
    surfaceContainerHighest = Color(0xFF3A3029),
    outline = Color(0xFFA09080),
    outlineVariant = Color(0xFF4A3F36),
    error = Color(0xFFF2A69D),
    onError = Color(0xFF5C120C),
    errorContainer = Color(0xFF7D231C),
    onErrorContainer = Color(0xFFFCDAD5)
)

/** Textos un poco más grandes y con más peso en títulos: cómodos de leer para cualquier edad. */
private val TipografiaBase = Typography()
private val Tipografia = TipografiaBase.copy(
    headlineMedium = TipografiaBase.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = TipografiaBase.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = TipografiaBase.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = TipografiaBase.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    titleSmall = TipografiaBase.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyMedium = TipografiaBase.bodyMedium.copy(fontSize = 15.sp),
    labelLarge = TipografiaBase.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
)

private val Formas = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PrestaAulaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Tipografia,
        shapes = Formas,
        content = content
    )
}
