package com.magi.asistencia.datos

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.io.File

/** Quién ha entrado. El token se queda en el almacenamiento privado de la app. */
object Cuenta {
    private lateinit var prefs: SharedPreferences

    /** Informes descargados: llevan nombres de personas, así que se borran al salir. */
    lateinit var informes: File
        private set

    var usuario: Usuario? by mutableStateOf(null)
        private set
    var token: String? = null
        private set

    /** Por qué se cerró la sesión, para contarlo en el login. */
    var aviso: String? by mutableStateOf(null)

    fun preparar(contexto: Context) {
        prefs = contexto.getSharedPreferences("cuenta", Context.MODE_PRIVATE)
        informes = File(contexto.cacheDir, "informes")
        val dni = prefs.getString("dni", null) ?: return
        token = prefs.getString("token", null)
        usuario = Usuario(dni, prefs.getString("nombre", null).orEmpty(), prefs.getBoolean("admin", false))
    }

    fun abrir(entrada: Entrada) {
        prefs.edit {
            putString("token", entrada.token)
            putString("dni", entrada.usuario.dni)
            putString("nombre", entrada.usuario.nombre)
            putBoolean("admin", entrada.usuario.admin)
        }
        token = entrada.token
        usuario = entrada.usuario
        aviso = null
    }

    fun cerrar(motivo: String? = null) {
        prefs.edit { clear() }
        informes.deleteRecursively()
        token = null
        usuario = null
        aviso = motivo
    }
}
