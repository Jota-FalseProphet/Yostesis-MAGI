package com.magi.asistencia.datos

import android.os.SystemClock
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

// Lo que entra y sale de la API (docs/api.md). Las fechas y horas viajan como texto.

@Serializable data class Usuario(val dni: String, val nombre: String, val admin: Boolean)
@Serializable data class Entrada(val token: String, val usuario: Usuario)
@Serializable data class Credenciales(val dni: String, val password: String)
@Serializable data class CambioPassword(val actual: String, val nueva: String)

@Serializable data class Tramo(val entrada: String, val salida: String? = null)
@Serializable data class Fichaje(
    val dentro: Boolean,
    val segundos: Long,
    val tramos: List<Tramo> = emptyList(),
    @Transient val recibido: Long = SystemClock.elapsedRealtime(),
)
@Serializable data class Dia(val fecha: String, val segundos: Long)
@Serializable data class Resumen(val libres: Int, val cubiertas: Int, val perdidas: Int, val mias: Int)

@Serializable data class Inicio(
    val fecha: String,
    val fichaje: Fichaje,
    val semana: List<Dia> = emptyList(),
    val guardias: Resumen,
    val proximas: List<Guardia> = emptyList(),
)

@Serializable enum class Estado { LIBRE, CUBIERTA, PERDIDA }

@Serializable data class Guardia(
    val idSesion: Int,
    val desde: String,
    val hasta: String,
    val grupo: String? = null,
    val aula: String? = null,
    val ausente: String,
    val cubre: String? = null,
    val mia: Boolean = false,
    val estado: Estado,
)

@Serializable data class GuardiaHecha(
    val fecha: String,
    val desde: String,
    val hasta: String,
    val grupo: String? = null,
    val aula: String? = null,
    val ausente: String,
    val cubre: String,
)

@Serializable data class Docente(val id: Int, val dni: String, val nombre: String)
@Serializable data class DocenteNuevo(val dni: String, val nombre: String, val apellidos: String, val password: String)
@Serializable data class PasswordNueva(val password: String)
@Serializable data class Grupo(val id: Int, val nombre: String)

@Serializable data class Sesion(val id: Int, val desde: String, val hasta: String, val grupo: String? = null)

@Serializable enum class Motivo(val texto: String) {
    BAJA_MEDICA("Baja médica"), PERMISO("Permiso"), OTROS("Otros")
}

@Serializable data class Ausencia(
    val idDocente: Int,
    val fecha: String,
    val motivo: Motivo,
    val diaCompleto: Boolean,
    val sesiones: List<Int>,
)

@Serializable data class Falta(
    val fecha: String,
    val desde: String,
    val hasta: String,
    val docente: String,
    val grupo: String? = null,
    val cubre: String? = null,
)
