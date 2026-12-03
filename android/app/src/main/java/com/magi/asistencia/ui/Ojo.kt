package com.magi.asistencia.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.magi.asistencia.datos.Fichaje
import kotlinx.coroutines.delay

private const val JORNADA = 7 * 3600f
private val Suave = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

/** Cuenta desde lo último que dijo el servidor, sin depender del reloj del móvil. */
@Composable
fun segundosEnVivo(fichaje: Fichaje): Long {
    fun ahora() = fichaje.segundos +
        if (fichaje.dentro) (SystemClock.elapsedRealtime() - fichaje.recibido) / 1000 else 0
    val segundos by produceState(ahora(), fichaje) {
        value = ahora()
        while (fichaje.dentro) {
            delay(1000)
            value = ahora()
        }
    }
    return segundos
}

/** El ojo hecho reloj: se abre al empezar la jornada y el iris se llena hasta las 7 horas. */
@Composable
fun OjoReloj(segundos: Long, dentro: Boolean, modifier: Modifier = Modifier) {
    val apertura = remember { Animatable(0f) }
    val lleno = remember { Animatable(0f) }
    LaunchedEffect(dentro) { apertura.animateTo(if (dentro) 1f else 0f, tween(700, easing = Suave)) }
    LaunchedEffect(segundos / 60) { lleno.animateTo((segundos / JORNADA).coerceAtMost(1f), tween(900, easing = Suave)) }

    val colores = MaterialTheme.colorScheme
    val medidor = rememberTextMeasurer()
    val etiqueta = "Jornada ${if (dentro) "en marcha" else "parada"}. Hoy llevas ${duracionHablada(segundos)}"
    Canvas(
        modifier.widthIn(max = 400.dp).fillMaxWidth().aspectRatio(4 / 3f).semantics { contentDescription = etiqueta }
    ) {
        val abierto = apertura.value
        // Se dibuja en un lienzo de 400 × 300, el mismo de la web.
        scale(size.width / 400f, Offset.Zero) {
            drawPath(Pliegue, colores.outlineVariant, style = Stroke(6f, cap = StrokeCap.Round))
            parpados(abierto, lerp(colores.onSurfaceVariant, colores.secondary, abierto))

            val caja = Offset(126f, 76f)
            val tamano = Size(148f, 148f)
            drawArc(colores.outlineVariant, 0f, 360f, false, caja, tamano, alpha = abierto, style = Stroke(14f))
            drawArc(
                Amarillo, -90f, lleno.value * 360f, false, caja, tamano,
                alpha = abierto, style = Stroke(14f, cap = StrokeCap.Round),
            )
            val titular = TextStyle(colores.onSurface, fontFamily = Montserrat, fontWeight = FontWeight.Bold).cifras()
            centrado(medidor, reloj(segundos), titular, 42f, 160f)
            centrado(medidor, "de 7 horas", titular.copy(colores.onSurfaceVariant, fontWeight = FontWeight.SemiBold), 14f, 183f)
        }
    }
}

/** Con el ojo cerrado queda la marca del párpado; abierto, la tapa el propio contorno. */
private val Pliegue = Path().apply {
    moveTo(20f, 150f)
    cubicTo(105f, 30f, 295f, 30f, 380f, 150f)
}

/** Contorno, pestañas y eje. Al cerrarse, los dos párpados se juntan en un solo trazo. */
private fun DrawScope.parpados(abierto: Float, color: Color) {
    val ojo = Path().apply {
        for (cima in listOf(30f, 270f)) {
            val y = lerp(244f, cima, abierto)
            moveTo(20f, 150f)
            cubicTo(105f, y, 295f, y, 380f, 150f)
        }
        for (lado in listOf(-1, 1)) {
            moveTo(200f + lado * lerp(94f, 104f, abierto), lerp(222f, 226f, abierto))
            lineTo(200f + lado * lerp(110f, 120f, abierto), lerp(249f, 252f, abierto))
        }
        moveTo(200f, 6f)
        lineTo(200f, 38f)
        moveTo(200f, 262f)
        lineTo(200f, 294f)
    }
    drawPath(ojo, color, style = Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Texto centrado con la línea base en [base]. Mide en el lienzo, no en sp: el ojo ya ocupa todo el ancho. */
private fun DrawScope.centrado(medidor: TextMeasurer, texto: String, estilo: TextStyle, cuerpo: Float, base: Float) {
    val medido = medidor.measure(texto, estilo.copy(fontSize = cuerpo.toSp()))
    drawText(medido, topLeft = Offset(200f - medido.size.width / 2f, base - medido.firstBaseline))
}
