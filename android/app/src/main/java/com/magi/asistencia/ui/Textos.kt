package com.magi.asistencia.ui

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val Espana: Locale = Locale.forLanguageTag("es-ES")

fun hoy(): LocalDate = LocalDate.now(ZoneId.of("Europe/Madrid"))

/** "08:55:00" → "08:55" */
fun hora(h: String) = h.take(5)

/** Segundos → "3:42" */
fun reloj(segundos: Long) = "%d:%02d".format(Espana, segundos / 3600, segundos / 60 % 60)

/** Para quien escucha la pantalla: "3 horas y 42 minutos". */
fun duracionHablada(segundos: Long) = "${segundos / 3600} horas y ${segundos / 60 % 60} minutos"

fun dia(fecha: String, formato: String = "EEEE, d 'de' MMMM") = dia(LocalDate.parse(fecha), formato)

fun dia(fecha: LocalDate, formato: String = "EEEE, d 'de' MMMM"): String =
    fecha.format(DateTimeFormatter.ofPattern(formato, Espana)).replaceFirstChar { it.uppercase(Espana) }

fun lugar(grupo: String?, aula: String?) = listOfNotNull(grupo, aula).joinToString(" · ")
