package com.magi.asistencia.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.magi.asistencia.BuildConfig
import com.magi.asistencia.datos.Api
import com.magi.asistencia.datos.Cuenta
import com.magi.asistencia.datos.Envio
import com.magi.asistencia.datos.Usuario
import com.magi.asistencia.datos.avisos
import com.magi.asistencia.ui.Apagado
import com.magi.asistencia.ui.Boton
import com.magi.asistencia.ui.Campo
import com.magi.asistencia.ui.Fallo
import com.magi.asistencia.ui.Iconos
import com.magi.asistencia.ui.Pantalla
import com.magi.asistencia.ui.Rotulo
import com.magi.asistencia.ui.Tarjeta

@Composable
fun PantallaPerfil(usuario: Usuario, verAyuda: () -> Unit) {
    val actual = remember { TextFieldState() }
    val nueva = remember { TextFieldState() }
    val envio = viewModel<Envio>()
    fun teclado(accion: ImeAction) = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = accion)
    Pantalla(usuario.nombre, "${usuario.dni} · ${if (usuario.admin) "Administración" else "Profesorado"}") {
        item {
            Tarjeta(dentro = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Rotulo("Cambiar contraseña")
                    Campo("Contraseña actual", actual, teclado = teclado(ImeAction.Next), secreto = true)
                    Campo("Contraseña nueva (8 caracteres o más)", nueva, teclado = teclado(ImeAction.Done), secreto = true)
                    Fallo(envio.error)
                    Boton(
                        "Cambiar contraseña", Modifier.fillMaxWidth(), cargando = envio.enviando,
                        activo = actual.text.isNotEmpty() && nueva.text.isNotEmpty(),
                    ) {
                        envio.enviar {
                            Cuenta.abrir(Api.cambiarPassword(actual.text.toString(), nueva.text.toString()))
                            actual.clearText()
                            nueva.clearText()
                            avisos.send("Contraseña cambiada")
                        }
                    }
                }
            }
        }
        item {
            Boton("Qué es M.A.G.I y cómo se usa", Modifier.fillMaxWidth().padding(bottom = 10.dp), principal = false, icono = Iconos.Ayuda, alPulsar = verAyuda)
            Boton("Cerrar sesión", Modifier.fillMaxWidth(), principal = false, icono = Iconos.Salir) { Cuenta.cerrar() }
            Apagado("M.A.G.I ${BuildConfig.VERSION_NAME}", Modifier.fillMaxWidth().padding(top = 20.dp), alineado = TextAlign.Center)
        }
    }
}
