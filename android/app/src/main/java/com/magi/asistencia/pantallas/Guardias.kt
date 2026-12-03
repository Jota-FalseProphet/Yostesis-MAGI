package com.magi.asistencia.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.magi.asistencia.datos.Api
import com.magi.asistencia.datos.Envio
import com.magi.asistencia.datos.ErrorApi
import com.magi.asistencia.datos.Estado
import com.magi.asistencia.datos.Guardia
import com.magi.asistencia.datos.Usuario
import com.magi.asistencia.datos.avisos
import com.magi.asistencia.datos.cargaDe
import com.magi.asistencia.ui.Apagado
import com.magi.asistencia.ui.Boton
import com.magi.asistencia.ui.Iconos
import com.magi.asistencia.ui.Pantalla
import com.magi.asistencia.ui.Pregunta
import com.magi.asistencia.ui.Raya
import com.magi.asistencia.ui.RotuloDia
import com.magi.asistencia.ui.Tarjeta
import com.magi.asistencia.ui.Vacio
import com.magi.asistencia.ui.cifras
import com.magi.asistencia.ui.hora
import com.magi.asistencia.ui.lugar
import com.magi.asistencia.ui.segun

@Composable
fun PantallaGuardias(usuario: Usuario, apuntarAusencia: () -> Unit) {
    val carga = cargaDe("guardias") { Api.guardias() }
    Pantalla("Guardias", "Clases de hoy sin su docente", carga) {
        segun(carga) { guardias ->
            if (guardias.isEmpty()) item { Tarjeta { Vacio("Hoy no falta nadie", "Sin clases que cubrir.") } }
            items(guardias.groupBy { it.desde to it.hasta }.toList()) { (tramo, clases) ->
                Text(
                    "${hora(tramo.first)} – ${hora(tramo.second)}", Modifier.padding(start = 6.dp, bottom = 8.dp),
                    MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall.cifras(),
                )
                Tarjeta {
                    clases.forEachIndexed { i, guardia ->
                        if (i > 0) Raya()
                        FilaGuardia(guardia, usuario.admin, conHora = false) { carga.cargar() }
                    }
                }
            }
            if (usuario.admin) item {
                Boton("Apuntar ausencia", Modifier.fillMaxWidth(), principal = false, icono = Iconos.Ausencia, alPulsar = apuntarAusencia)
            }
        }
    }
}

@Composable
fun FilaGuardia(guardia: Guardia, admin: Boolean, conHora: Boolean = true, alCambiar: () -> Unit) {
    var preguntar by rememberSaveable { mutableStateOf(false) }
    val colores = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        if (conHora) Horas(guardia.desde, guardia.hasta)
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(lugar(guardia.grupo ?: "Sin grupo", guardia.aula), style = MaterialTheme.typography.titleMedium)
            Apagado("Falta ${guardia.ausente}")
            if (guardia.cubre != null && !guardia.mia) Apagado("La cubre ${guardia.cubre}")
        }
        when {
            guardia.mia -> Marca("Tuya", Iconos.Hecho, colores.tertiary)
            guardia.estado == Estado.CUBIERTA -> Marca("Cubierta", Iconos.Hecho, colores.tertiary)
            guardia.estado == Estado.PERDIDA -> Marca("Sin cubrir", Iconos.Aviso, colores.error)
            admin -> Marca("Por cubrir", Iconos.Aviso, colores.onSurface)
            else -> Boton("Cubrir") { preguntar = true }
        }
    }
    if (preguntar) {
        val envio = viewModel<Envio>(key = "cubrir")
        Pregunta(
            "¿Cubres esta guardia?",
            "${lugar(guardia.grupo, guardia.aula)}, de ${hora(guardia.desde)} a ${hora(guardia.hasta)}. Quedará a tu nombre.",
            "Cubrir", "Ahora no", envio.enviando, { preguntar = false },
        ) {
            envio.enviar {
                try {
                    Api.cubrir(guardia.idSesion)
                    avisos.send("Guardia tuya. ¡Gracias!")
                } catch (e: ErrorApi) {
                    avisos.send(e.message!!) // casi siempre, que otra persona ha llegado antes
                }
                preguntar = false
                alCambiar()
            }
        }
    }
}

@Composable
private fun Horas(desde: String, hasta: String) = Column(Modifier.widthIn(min = 42.dp)) {
    Text(hora(desde), style = MaterialTheme.typography.titleSmall.cifras())
    Apagado(hora(hasta), estilo = MaterialTheme.typography.bodyMedium.cifras())
}

/** Estado con icono y texto: el color nunca va solo. */
@Composable
fun Marca(texto: String, icono: ImageVector, color: Color) =
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, null, Modifier.size(17.dp), color)
        Text(texto, color = color, style = MaterialTheme.typography.titleSmall)
    }

@Composable
fun PantallaHistorial(usuario: Usuario) {
    val carga = cargaDe("historial") { Api.historial() }
    Pantalla("Historial", if (usuario.admin) "Las últimas guardias del centro" else "Guardias que has cubierto", carga) {
        segun(carga) { hechas ->
            if (hechas.isEmpty()) item {
                Tarjeta { Vacio("Aún no hay ninguna", "Cuando cubras una guardia, quedará apuntada aquí.") }
            }
            items(hechas.groupBy { it.fecha }.toList()) { (fecha, delDia) ->
                RotuloDia(fecha)
                Tarjeta {
                    delDia.forEachIndexed { i, h ->
                        if (i > 0) Raya()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                            Horas(h.desde, h.hasta)
                            Column(Modifier.weight(1f)) {
                                Text(lugar(h.grupo ?: "Sin grupo", h.aula), style = MaterialTheme.typography.titleMedium)
                                Apagado(if (usuario.admin) "${h.cubre} cubrió a ${h.ausente}" else "En lugar de ${h.ausente}")
                            }
                        }
                    }
                }
            }
        }
    }
}
