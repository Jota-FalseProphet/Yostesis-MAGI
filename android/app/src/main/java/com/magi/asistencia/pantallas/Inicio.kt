package com.magi.asistencia.pantallas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.magi.asistencia.datos.Api
import com.magi.asistencia.datos.Carga
import com.magi.asistencia.datos.Envio
import com.magi.asistencia.datos.Inicio
import com.magi.asistencia.datos.Usuario
import com.magi.asistencia.datos.avisos
import com.magi.asistencia.datos.cargaDe
import com.magi.asistencia.ui.Amarillo
import com.magi.asistencia.ui.Apagado
import com.magi.asistencia.ui.Boton
import com.magi.asistencia.ui.Fallo
import com.magi.asistencia.ui.OjoReloj
import com.magi.asistencia.ui.Pantalla
import com.magi.asistencia.ui.Raya
import com.magi.asistencia.ui.Rotulo
import com.magi.asistencia.ui.Tarjeta
import com.magi.asistencia.ui.Vacio
import com.magi.asistencia.ui.cifras
import com.magi.asistencia.ui.dia
import com.magi.asistencia.ui.duracionHablada
import com.magi.asistencia.ui.hora
import com.magi.asistencia.ui.hoy
import com.magi.asistencia.ui.reloj
import com.magi.asistencia.ui.segun
import com.magi.asistencia.ui.segundosEnVivo

@Composable
fun PantallaInicio(usuario: Usuario, verGuardias: () -> Unit) {
    val carga = cargaDe("inicio") { Api.inicio() }
    val fecha = carga.datos?.fecha ?: hoy().toString()
    Pantalla("Hola, ${usuario.nombre.substringBefore(' ')}", dia(fecha), carga) {
        segun(carga) { datos ->
            item { Jornada(datos, carga) }
            item { Semana(datos) }
            item {
                Tarjeta {
                    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Rotulo("Clases sin docente", Modifier.weight(1f))
                        TextButton(verGuardias, Modifier.heightIn(min = 48.dp)) { Text("Ver todas") }
                    }
                    if (datos.proximas.isEmpty()) Vacio("Todo cubierto", "Si falta alguien, la clase aparecerá aquí.")
                    datos.proximas.forEachIndexed { i, guardia ->
                        if (i > 0) Raya()
                        FilaGuardia(guardia, usuario.admin) { carga.cargar() }
                    }
                }
            }
        }
    }
}

@Composable
private fun Jornada(datos: Inicio, carga: Carga<Inicio>) {
    val fichaje = datos.fichaje
    val segundos = segundosEnVivo(fichaje)
    val envio = viewModel<Envio>(key = "fichar")
    val toque = LocalHapticFeedback.current
    val ultimo = fichaje.tramos.lastOrNull()
    Column(Modifier.fillMaxWidth().padding(bottom = 28.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
        OjoReloj(segundos, fichaje.dentro, Modifier.padding(horizontal = 8.dp))
        Apagado(
            when {
                ultimo == null -> "Aún no has fichado hoy"
                ultimo.salida == null -> "Desde las ${hora(ultimo.entrada)}"
                else -> "Saliste a las ${hora(ultimo.salida)}"
            },
            estilo = MaterialTheme.typography.bodyLarge,
        )
        Boton(
            if (fichaje.dentro) "Terminar jornada" else if (ultimo != null) "Volver a entrar" else "Empezar jornada",
            Modifier.fillMaxWidth(0.82f).heightIn(min = 56.dp),
            principal = !fichaje.dentro, cargando = envio.enviando,
        ) {
            toque.performHapticFeedback(HapticFeedbackType.Confirm)
            envio.enviar {
                val nuevo = Api.fichar(entrada = !fichaje.dentro)
                carga.datos = datos.copy(fichaje = nuevo)
                avisos.send(if (nuevo.dentro) "Jornada en marcha" else "Jornada terminada: ${reloj(nuevo.segundos)} h")
            }
        }
        Fallo(envio.error)
    }
}

@Composable
private fun Semana(datos: Inicio) {
    val enVivo = segundosEnVivo(datos.fichaje)
    val dias = datos.semana.map { if (it.fecha == datos.fecha) it.copy(segundos = enVivo) else it }
    val letra = MaterialTheme.typography
    Tarjeta(dentro = 18.dp) {
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Rotulo("Esta semana")
            Text("${reloj(dias.sumOf { it.segundos })} h", style = letra.titleMedium.cifras())
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            for (d in dias) {
                val esHoy = d.fecha == datos.fecha
                val alto by animateFloatAsState((d.segundos / (8 * 3600f)).coerceAtMost(1f), label = "barra")
                Column(
                    Modifier.weight(1f).clearAndSetSemantics { contentDescription = "${dia(d.fecha, "EEEE")}: ${duracionHablada(d.segundos)}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.height(84.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.06f)),
                        Alignment.BottomCenter,
                    ) {
                        Box(
                            Modifier.fillMaxWidth().fillMaxHeight(alto).clip(RoundedCornerShape(12.dp))
                                .background(if (esHoy) Amarillo else Amarillo.copy(alpha = 0.4f)),
                        )
                    }
                    Text(
                        dia(d.fecha, "EEE"), Modifier.padding(top = 8.dp),
                        color = if (esHoy) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = letra.titleSmall, maxLines = 1, textAlign = TextAlign.Center,
                    )
                    Apagado(if (d.segundos > 0) reloj(d.segundos) else "–", estilo = letra.bodySmall.cifras())
                }
            }
        }
    }
}
