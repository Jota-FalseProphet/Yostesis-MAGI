package com.magi.asistencia.pantallas

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.magi.asistencia.datos.Api
import com.magi.asistencia.datos.Docente
import com.magi.asistencia.datos.Envio
import com.magi.asistencia.datos.Falta
import com.magi.asistencia.datos.Grupo
import com.magi.asistencia.datos.avisos
import com.magi.asistencia.datos.cargaDe
import com.magi.asistencia.ui.Apagado
import com.magi.asistencia.ui.Boton
import com.magi.asistencia.ui.Dialogo
import com.magi.asistencia.ui.Fallo
import com.magi.asistencia.ui.Iconos
import com.magi.asistencia.ui.Opciones
import com.magi.asistencia.ui.Pantalla
import com.magi.asistencia.ui.Raya
import com.magi.asistencia.ui.Rotulo
import com.magi.asistencia.ui.RotuloDia
import com.magi.asistencia.ui.Selector
import com.magi.asistencia.ui.Tarjeta
import com.magi.asistencia.ui.Vacio
import com.magi.asistencia.ui.cifras
import com.magi.asistencia.ui.dia
import com.magi.asistencia.ui.hora
import com.magi.asistencia.ui.hoy
import com.magi.asistencia.ui.segun
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

private enum class Periodo(val texto: String) {
    SEMANA("Semana"), MES("Mes"), TRIMESTRE("Tres meses"), CURSO("Curso");

    /** Los mismos periodos que la web, para que los números cuadren. */
    fun rango(): Pair<LocalDate, LocalDate> {
        val hoy = hoy()
        val mes = YearMonth.from(hoy)
        val curso = if (hoy.monthValue >= 9) hoy.year else hoy.year - 1
        return when (this) {
            SEMANA -> hoy.with(DayOfWeek.MONDAY) to hoy.with(DayOfWeek.SUNDAY)
            MES -> mes.atDay(1) to mes.atEndOfMonth()
            TRIMESTRE -> mes.minusMonths(2).atDay(1) to mes.atEndOfMonth()
            CURSO -> LocalDate.of(curso, 9, 1) to LocalDate.of(curso + 1, 6, 30)
        }
    }
}

/** Solo cuenta como "Sin cubrir" cuando la clase ya ha terminado. */
private fun Falta.pasada() = LocalDate.parse(fecha).atTime(LocalTime.parse(hasta)) < LocalDateTime.now(ZoneId.of("Europe/Madrid"))

@Composable
fun PantallaInformes() {
    var periodo by remember { mutableStateOf(Periodo.SEMANA) }
    var docente by remember { mutableStateOf<Docente?>(null) }
    var grupo by remember { mutableStateOf<Grupo?>(null) }
    var fichero by remember { mutableStateOf<File?>(null) }

    val (desde, hasta) = periodo.rango()
    val filtro = listOfNotNull(
        "desde=$desde", "hasta=$hasta", docente?.let { "idDocente=${it.id}" }, grupo?.let { "idGrupo=${it.id}" },
    ).joinToString("&")
    val faltas = cargaDe("faltas") { Api.faltas(filtro) }
    val docentes = cargaDe("docentes") { Api.docentes() }
    val grupos = cargaDe("grupos") { Api.grupos() }
    val envio = viewModel<Envio>(key = "informe")
    LifecycleResumeEffect(Unit) {
        docentes.cargar()
        grupos.cargar()
        onPauseOrDispose {}
    }

    Pantalla("Informe de faltas", "Del ${dia(desde, "d 'de' MMMM")} al ${dia(hasta, "d 'de' MMMM")}", faltas, filtro) {
        item {
            Tarjeta(dentro = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Opciones("Periodo", Periodo.entries.map { it to it.texto }, periodo) { periodo = it }
                    Selector("Docente", docentes.datos.orEmpty(), docente, { it.nombre }, ninguno = "Todo el profesorado") { docente = it }
                    Selector("Grupo", grupos.datos.orEmpty(), grupo, { it.nombre }, ninguno = "Todos los grupos") { grupo = it }
                }
            }
        }
        segun(faltas) { lista ->
            if (lista.isEmpty()) {
                item { Tarjeta { Vacio("Sin faltas en este periodo") } }
                return@segun
            }
            item {
                Column(Modifier.padding(start = 6.dp, end = 6.dp, bottom = 20.dp), Arrangement.spacedBy(12.dp)) {
                    Column {
                        Rotulo(if (lista.size == 1) "1 clase sin docente" else "${lista.size} clases sin docente")
                        val cubiertas = lista.count { it.cubre != null }
                        Apagado(if (cubiertas == 1) "1 cubierta" else "$cubiertas cubiertas")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for ((extension, nombre) in listOf("pdf" to "PDF", "xlsx" to "Excel")) {
                            Boton(nombre, Modifier.weight(1f), principal = false, activo = !envio.enviando, icono = Iconos.Documento) {
                                envio.enviar { fichero = Api.informe(filtro, "faltas_${desde}_$hasta", extension) }
                            }
                        }
                    }
                    Fallo(envio.error)
                }
            }
            items(lista.groupBy { it.fecha }.toList()) { (fecha, delDia) ->
                RotuloDia(fecha)
                Tarjeta {
                    delDia.forEachIndexed { i, falta ->
                        if (i > 0) Raya()
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                            Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
                        ) {
                            Text(hora(falta.desde), Modifier.widthIn(min = 42.dp), style = MaterialTheme.typography.titleSmall.cifras())
                            Column(Modifier.weight(1f)) {
                                Text(falta.docente, style = MaterialTheme.typography.titleMedium)
                                Apagado(listOfNotNull(falta.grupo, falta.cubre?.let { "Cubrió $it" }).joinToString(" · "))
                            }
                            if (falta.cubre == null) {
                                if (falta.pasada()) Marca("Sin cubrir", Iconos.Aviso, MaterialTheme.colorScheme.error)
                                else Apagado("Por cubrir", estilo = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    val contexto = LocalContext.current
    fichero?.let { f ->
        Dialogo("Informe listo", { fichero = null }) {
            Apagado(f.name, estilo = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Boton("Compartir", Modifier.weight(1f), principal = false) { contexto.mandar(f, abrir = false); fichero = null }
                Boton("Abrir", Modifier.weight(1f)) { contexto.mandar(f, abrir = true); fichero = null }
            }
        }
    }
}

private fun Context.mandar(fichero: File, abrir: Boolean) {
    val uri = FileProvider.getUriForFile(this, "$packageName.informes", fichero)
    val tipo = if (fichero.extension == "pdf") "application/pdf"
    else "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    val intento = if (abrir) Intent(Intent.ACTION_VIEW).setDataAndType(uri, tipo)
    else Intent(Intent.ACTION_SEND).setType(tipo).putExtra(Intent.EXTRA_STREAM, uri)
    intento.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        startActivity(if (abrir) intento else Intent.createChooser(intento, null))
    } catch (_: ActivityNotFoundException) {
        avisos.trySend("No tienes ninguna app para abrir este archivo. Prueba a compartirlo.")
    }
}
