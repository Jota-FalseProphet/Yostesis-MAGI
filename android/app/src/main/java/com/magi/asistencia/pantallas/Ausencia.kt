package com.magi.asistencia.pantallas

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.magi.asistencia.datos.Api
import com.magi.asistencia.datos.Ausencia
import com.magi.asistencia.datos.Docente
import com.magi.asistencia.datos.Envio
import com.magi.asistencia.datos.Motivo
import com.magi.asistencia.datos.avisos
import com.magi.asistencia.datos.cargaDe
import com.magi.asistencia.ui.Apagado
import com.magi.asistencia.ui.Boton
import com.magi.asistencia.ui.CampoPulsable
import com.magi.asistencia.ui.Espana
import com.magi.asistencia.ui.Esperando
import com.magi.asistencia.ui.Fallo
import com.magi.asistencia.ui.Iconos
import com.magi.asistencia.ui.Opciones
import com.magi.asistencia.ui.Pantalla
import com.magi.asistencia.ui.Selector
import com.magi.asistencia.ui.Tarjeta
import com.magi.asistencia.ui.cifras
import com.magi.asistencia.ui.dia
import com.magi.asistencia.ui.hora
import com.magi.asistencia.ui.hoy
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun PantallaAusencia() {
    var docente by remember { mutableStateOf<Docente?>(null) }
    var fecha by remember { mutableStateOf(hoy()) }
    var motivo by remember { mutableStateOf(Motivo.BAJA_MEDICA) }
    var diaCompleto by remember { mutableStateOf(true) }
    var elegidas by remember { mutableStateOf(emptySet<Int>()) }
    var calendario by remember { mutableStateOf(false) }

    val docentes = cargaDe("docentes") { Api.docentes() }
    val sesiones = cargaDe("sesiones") { docente?.let { Api.sesiones(it.id, fecha.toString()) }.orEmpty() }
    val envio = viewModel<Envio>()
    LaunchedEffect(docente, fecha) {
        elegidas = emptySet()
        sesiones.datos = null
        sesiones.cargar()
    }

    Pantalla("Apuntar ausencia", "Sus clases saldrán en Guardias para que alguien las cubra", docentes) {
        item {
            Tarjeta(dentro = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Selector("Docente", docentes.datos.orEmpty(), docente, { it.nombre }) { docente = it }
                    CampoPulsable("Día", dia(fecha), Iconos.Calendario) { calendario = true }
                    Opciones("Motivo", Motivo.entries.map { it to it.texto }, motivo) { motivo = it }
                    Opciones("Cuánto falta", listOf(true to "Todo el día", false to "Solo algunas clases"), diaCompleto) { diaCompleto = it }
                    val clases = sesiones.datos
                    if (!diaCompleto) when {
                        docente == null -> Apagado("Elige primero a la persona.")
                        sesiones.error != null -> Fallo(sesiones.error)
                        clases == null -> Esperando()
                        clases.isEmpty() -> Apagado("No tiene clases ese día.")
                        else -> Column {
                            for (clase in clases) {
                                val esta = clase.id in elegidas
                                Row(
                                    Modifier.fillMaxWidth()
                                        .toggleable(esta, role = Role.Checkbox) { elegidas = if (it) elegidas + clase.id else elegidas - clase.id }
                                        .heightIn(min = 48.dp),
                                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                                ) {
                                    Checkbox(esta, null)
                                    Text(hora(clase.desde), style = MaterialTheme.typography.titleMedium.cifras())
                                    Apagado(clase.grupo ?: "Sin grupo", estilo = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                    Fallo(envio.error)
                    Boton(
                        "Apuntar ausencia", Modifier.fillMaxWidth(), cargando = envio.enviando,
                        activo = docente != null && (diaCompleto || elegidas.isNotEmpty()),
                    ) {
                        val quien = docente!!
                        envio.enviar {
                            Api.registrar(Ausencia(quien.id, fecha.toString(), motivo, diaCompleto, elegidas.toList()))
                            avisos.send("Ausencia de ${quien.nombre} apuntada")
                            docente = null
                        }
                    }
                }
            }
        }
    }
    if (calendario) Calendario(fecha, { calendario = false }) { fecha = it }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Calendario(fecha: LocalDate, alCerrar: () -> Unit, alElegir: (LocalDate) -> Unit) {
    val estado = remember { DatePickerState(Espana, fecha.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()) }
    DatePickerDialog(
        onDismissRequest = alCerrar,
        confirmButton = {
            TextButton({
                estado.selectedDateMillis?.let { alElegir(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                alCerrar()
            }) { Text("Elegir") }
        },
        dismissButton = { TextButton(alCerrar) { Text("Cancelar") } },
    ) {
        // El calendario toma el idioma del móvil; aquí todo va en español.
        val configuracion = Configuration(LocalConfiguration.current).apply { setLocale(Espana) }
        CompositionLocalProvider(LocalConfiguration provides configuracion) {
            DatePicker(estado, title = null, headline = null, showModeToggle = false)
        }
    }
}
