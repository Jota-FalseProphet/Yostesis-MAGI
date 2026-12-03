package com.magi.asistencia.datos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** Mensajes breves que salen abajo, vengan de la pantalla que vengan. */
val avisos = Channel<String>(Channel.BUFFERED)

/** Los datos de una pantalla: se piden al entrar y se pueden volver a pedir. */
class Carga<T>(var pedir: suspend () -> T) : ViewModel() {
    var datos: T? by mutableStateOf(null)
    var error: String? by mutableStateOf(null)
        private set
    var refrescando by mutableStateOf(false)
        private set
    private var trabajo: Job? = null

    fun cargar(aMano: Boolean = false) {
        trabajo?.cancel()
        refrescando = aMano
        trabajo = viewModelScope.launch {
            try {
                datos = pedir()
                error = null
            } catch (e: ErrorApi) {
                error = e.message
                if (datos != null) avisos.send(e.message!!)
            }
            refrescando = false
        }
    }
}

@Composable
fun <T> cargaDe(clave: String, pedir: suspend () -> T): Carga<T> =
    viewModel<Carga<T>>(key = clave) { Carga(pedir) }.also { it.pedir = pedir }

/** Una acción que cambia algo: evita el doble toque y guarda el error para enseñarlo. */
class Envio : ViewModel() {
    var enviando by mutableStateOf(false)
        private set
    var error: String? by mutableStateOf(null)

    fun enviar(accion: suspend () -> Unit) {
        if (enviando) return
        enviando = true
        error = null
        viewModelScope.launch {
            try {
                accion()
            } catch (e: ErrorApi) {
                error = e.message
            } finally {
                enviando = false
            }
        }
    }
}
