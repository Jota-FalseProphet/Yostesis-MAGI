package com.magi.asistencia.pantallas

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.magi.asistencia.R
import com.magi.asistencia.datos.Api
import com.magi.asistencia.datos.Cuenta
import com.magi.asistencia.datos.Envio
import com.magi.asistencia.ui.Apagado
import com.magi.asistencia.ui.Boton
import com.magi.asistencia.ui.Campo
import com.magi.asistencia.ui.Fallo
import com.magi.asistencia.ui.Tarjeta

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Login() {
    val dni = rememberTextFieldState()
    val password = remember { TextFieldState() } // sin guardar: no debe acabar en el estado de la actividad
    val envio = viewModel<Envio>()
    var ayuda by rememberSaveable { mutableStateOf(false) }
    if (ayuda) {
        BackHandler { ayuda = false }
        PantallaAyuda(null, entrar = { ayuda = false })
        return
    }
    val entrar = {
        if (dni.text.isBlank() || password.text.isEmpty()) envio.error = "Escribe tu DNI y tu contraseña."
        else envio.enviar { Cuenta.abrir(Api.entrar(dni.text.trim().toString(), password.text.toString())) }
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding(), Alignment.Center) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp).widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Con el teclado abierto, el logo cede el sitio al botón.
            AnimatedVisibility(!WindowInsets.isImeVisible) { Logo(Modifier.padding(bottom = 20.dp).height(168.dp)) }
            Image(painterResource(R.drawable.rotulo), "M.A.G.I", Modifier.padding(bottom = 12.dp).height(34.dp))
            Apagado("Fichajes, guardias y ausencias del centro", Modifier.padding(bottom = 22.dp), alineado = TextAlign.Center)
            Tarjeta(dentro = 20.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Campo(
                        "DNI o usuario", dni, Modifier.semantics { contentType = ContentType.Username },
                        KeyboardOptions(KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Next),
                    )
                    Campo(
                        "Contraseña", password, Modifier.semantics { contentType = ContentType.Password },
                        KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                        secreto = true, alAcabar = entrar,
                    )
                    Fallo(envio.error ?: Cuenta.aviso)
                    Boton("Entrar", Modifier.fillMaxWidth(), cargando = envio.enviando, alPulsar = entrar)
                }
            }
            Apagado("¿Sin cuenta o sin contraseña? Pídela en administración.", alineado = TextAlign.Center)
            TextButton({ ayuda = true }) { Text("Qué es M.A.G.I y cómo se usa") }
        }
    }
}

/** El dibujo original. En oscuro, el mismo con los trazos grises aclarados (drawable-night). */
@Composable
fun Logo(modifier: Modifier = Modifier) = Image(painterResource(R.drawable.logo), null, modifier)
