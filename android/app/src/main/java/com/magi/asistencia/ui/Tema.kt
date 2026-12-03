package com.magi.asistencia.ui

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.magi.asistencia.R

val Amarillo = Color(0xFFFFC913)
val Tinta = Color(0xFF1F1E1B)

// Los nombres de Material guardan aquí nuestros colores: surface es el cristal de las tarjetas, los
// surfaceContainer lo que flota (opaco), surfaceVariant los campos, tertiary «cubierta» y error «perdida».
// El fondo es transparente porque debajo va Modifier.fondo(); lleva color con alfa 0 para que Material
// siga distinguiendo claro de oscuro.
private val Claro = lightColorScheme(
    primary = Tinta, onPrimary = Color(0xFFF8F6F0),
    secondary = Color(0xFF535353),
    secondaryContainer = Color(0xFFE7E3D8), onSecondaryContainer = Tinta,
    tertiary = Color(0xFF2A7353), error = Color(0xFFAE3F2B),
    background = Color(0x00F3F1EA), onBackground = Tinta,
    surface = Color(0xCCFFFFFF), onSurface = Tinta,
    surfaceVariant = Color.White, onSurfaceVariant = Color(0xFF66625A),
    outline = Color(0xB3FFFFFF), outlineVariant = Color(0x1A1F1E1B),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFFEFB),
    surfaceContainer = Color(0xFFFFFEFB), surfaceContainerHigh = Color(0xFFFFFEFB),
    surfaceContainerHighest = Color(0xFFEFECE3),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFF4F2EC), onPrimary = Tinta,
    secondary = Color(0xFFD8D4C8),
    secondaryContainer = Color(0xFF3B3831), onSecondaryContainer = Color(0xFFF4F2EC),
    tertiary = Color(0xFF74C9A0), error = Color(0xFFF1937F),
    background = Color(0x00151412), onBackground = Color(0xFFF4F2EC),
    surface = Color(0x0FFFFFFF), onSurface = Color(0xFFF4F2EC),
    surfaceVariant = Color(0x12FFFFFF), onSurfaceVariant = Color(0xFFA8A498),
    outline = Color(0x1AFFFFFF), outlineVariant = Color(0x1CFFFFFF),
    surfaceContainerLowest = Color(0xFF151412), surfaceContainerLow = Color(0xFF24221E),
    surfaceContainer = Color(0xFF24221E), surfaceContainerHigh = Color(0xFF24221E),
    surfaceContainerHighest = Color(0xFF35322B),
)

@OptIn(ExperimentalTextApi::class)
private fun montserrat(peso: FontWeight) =
    Font(R.font.montserrat_regular, peso, variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)))

val Montserrat = FontFamily(
    montserrat(FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    montserrat(FontWeight.Bold),
)

private fun letra(cuerpo: Int, linea: Int, peso: FontWeight = FontWeight.Medium, entre: TextUnit = 0.sp) =
    TextStyle(fontFamily = Montserrat, fontSize = cuerpo.sp, lineHeight = linea.sp, fontWeight = peso, letterSpacing = entre)

private val Letra = Typography(
    headlineLarge = letra(27, 34, FontWeight.SemiBold, (-0.5).sp),
    headlineMedium = letra(23, 30, FontWeight.SemiBold, (-0.3).sp),
    headlineSmall = letra(20, 26, FontWeight.SemiBold, (-0.2).sp),
    titleLarge = letra(17, 24, FontWeight.SemiBold, (-0.2).sp),
    titleMedium = letra(15, 21, FontWeight.SemiBold),
    titleSmall = letra(13, 18, FontWeight.SemiBold),
    bodyLarge = letra(15, 21),
    bodyMedium = letra(13, 18),
    bodySmall = letra(12, 16),
    labelLarge = letra(14, 20, FontWeight.SemiBold),
    labelMedium = letra(12, 16, FontWeight.SemiBold),
    labelSmall = letra(11, 14, FontWeight.SemiBold),
)

/** Cifras de ancho fijo, para horas y duraciones. */
fun TextStyle.cifras() = copy(fontFeatureSettings = "tnum")

@Composable
fun TemaMagi(contenido: @Composable () -> Unit) =
    MaterialTheme(if (isSystemInDarkTheme()) Oscuro else Claro, typography = Letra, content = contenido)

@Composable
fun esOscuro() = MaterialTheme.colorScheme.onBackground.luminance() > 0.5f

/** Fondo de toda la app: un resplandor cálido arriba a la derecha y otro frío abajo a la izquierda. */
@Composable
fun Modifier.fondo(): Modifier {
    val oscuro = esOscuro()
    val base = if (oscuro) Color(0xFF151412) else Color(0xFFF3F1EA)
    val calido = if (oscuro) Color(0xFF3B3010) else Color(0xFFFFE9A3)
    val frio = if (oscuro) Color(0xFF18222A) else Color(0xFFD9E3EA)
    return drawWithCache {
        val radio = maxOf(size.width, size.height) * 0.55f
        val arriba = Brush.radialGradient(listOf(calido, calido.copy(alpha = 0f)), Offset(size.width, -radio * 0.15f), radio)
        val abajo = Brush.radialGradient(listOf(frio, frio.copy(alpha = 0f)), Offset(0f, size.height), radio)
        onDrawBehind {
            drawRect(base)
            drawRect(arriba)
            drawRect(abajo)
        }
    }
}

/** Tarjeta de cristal: sombra apenas visible, relleno translúcido y borde claro. */
@Composable
fun Modifier.cristal(radio: Dp = 20.dp): Modifier {
    val forma = RoundedCornerShape(radio)
    val colores = MaterialTheme.colorScheme
    return sombra(radio, if (esOscuro()) 0f else 0.06f)
        .background(colores.surface, forma)
        .border(1.dp, colores.outline, forma)
}

/** Lo que flota sobre el contenido va opaco, para que no se lea lo de debajo. */
@Composable
fun Modifier.flotante(radio: Dp): Modifier {
    val forma = RoundedCornerShape(radio)
    val colores = MaterialTheme.colorScheme
    return sombra(radio, 0.16f)
        .background(colores.surfaceContainer, forma)
        .border(1.dp, colores.outline, forma)
}

// La sombra se pinta recortando la pieza: con relleno translúcido, la de Material la ensucia por dentro.
private fun Modifier.sombra(radio: Dp, fuerza: Float) = drawWithCache {
    val pincel = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.argb((fuerza * 255).toInt(), 0, 0, 0)
        maskFilter = BlurMaskFilter(14.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
    }
    val r = radio.toPx()
    val baja = 4.dp.toPx()
    val pieza = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))) }
    onDrawBehind {
        if (fuerza > 0f) clipPath(pieza, ClipOp.Difference) {
            drawContext.canvas.nativeCanvas.drawRoundRect(0f, baja, size.width, size.height + baja, r, r, pincel)
        }
    }
}
