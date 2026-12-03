package com.magi.asistencia.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.magi.asistencia.Destino
import com.magi.asistencia.datos.Usuario
import com.magi.asistencia.ui.Amarillo
import com.magi.asistencia.ui.Apagado
import com.magi.asistencia.ui.Boton
import com.magi.asistencia.ui.Iconos
import com.magi.asistencia.ui.Pantalla
import com.magi.asistencia.ui.Raya
import com.magi.asistencia.ui.Rotulo
import com.magi.asistencia.ui.Tarjeta
import com.magi.asistencia.ui.Tinta

private class Paso(val titulo: String, val texto: String, val destino: Destino)

private val Siglas = listOf("M" to "onitora", "A" to "vanzada de", "G" to "uardias e", "I" to "nasistencias")

private val Docente = listOf(
    Paso("Empieza la jornada", "Al llegar, pulsa «Empezar jornada». El ojo se abre y va contando tus horas.", Destino.Inicio),
    Paso("Cubre una guardia", "Si alguien falta, su clase aparece en Guardias. Pulsa «Cubrir» y queda a tu nombre.", Destino.Guardias),
    Paso("Termina la jornada", "Al irte, pulsa «Terminar jornada». Si vuelves más tarde, puedes entrar otra vez.", Destino.Inicio),
    Paso("Repasa tus guardias", "En Historial están todas las que has cubierto.", Destino.Historial),
)

private val Administracion = listOf(
    Paso("Apunta una ausencia", "Elige a la persona y el día. Sus clases salen solas en Guardias.", Destino.Ausencia),
    Paso("Saca un informe", "Filtra por fechas, docente o grupo y descárgalo en PDF o Excel.", Destino.Informes),
    Paso("Lleva las cuentas", "Da de alta a docentes y cámbiales la contraseña si la olvidan.", Destino.Docentes),
)

/** Se ve también sin haber entrado: entonces no hay usuario y los pasos no llevan a ningún sitio. */
@Composable
fun PantallaAyuda(usuario: Usuario?, entrar: () -> Unit = {}, ir: (Destino) -> Unit = {}) = Pantalla(
    "Qué es M.A.G.I", "Para saber quién está, quién falta y quién cubre cada clase",
    accion = { if (usuario == null) Boton("Entrar", alPulsar = entrar) },
) {
    item {
        Tarjeta(dentro = 24.dp) {
            FlowRow(
                Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                Arrangement.spacedBy(24.dp), itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Logo(Modifier.height(176.dp))
                Column(
                    Modifier.clearAndSetSemantics { contentDescription = "Monitora Avanzada de Guardias e Inasistencias" },
                    Arrangement.spacedBy(10.dp),
                ) {
                    for ((letra, resto) in Siglas) Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Amarillo), Alignment.Center) {
                            Text(letra, color = Tinta, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(resto, Modifier.padding(start = 5.dp), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
    pasos("Tu día a día", Docente, ir.takeIf { usuario != null })
    if (usuario?.admin != false) pasos("Administración", Administracion, ir.takeIf { usuario != null })
}

private fun LazyListScope.pasos(titulo: String, pasos: List<Paso>, ir: ((Destino) -> Unit)?) = item {
    Rotulo(titulo, Modifier.padding(start = 6.dp, top = 8.dp, bottom = 10.dp))
    Tarjeta {
        pasos.forEachIndexed { i, paso ->
            if (i > 0) Raya()
            Row(
                Modifier.fillMaxWidth()
                    .then(if (ir != null) Modifier.clickable { ir(paso.destino) } else Modifier)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                    Text(paso.titulo, style = MaterialTheme.typography.titleMedium)
                    Apagado(paso.texto)
                }
                if (ir != null) Icon(Iconos.Sigue, null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
