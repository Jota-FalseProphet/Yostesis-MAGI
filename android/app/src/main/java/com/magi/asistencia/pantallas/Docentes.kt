package com.magi.asistencia.pantallas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.magi.asistencia.datos.Api
import com.magi.asistencia.datos.Docente
import com.magi.asistencia.datos.DocenteNuevo
import com.magi.asistencia.datos.Envio
import com.magi.asistencia.datos.avisos
import com.magi.asistencia.datos.cargaDe
import com.magi.asistencia.ui.Apagado
import com.magi.asistencia.ui.Boton
import com.magi.asistencia.ui.Campo
import com.magi.asistencia.ui.Dialogo
import com.magi.asistencia.ui.Fallo
import com.magi.asistencia.ui.Iconos
import com.magi.asistencia.ui.Pantalla
import com.magi.asistencia.ui.Raya
import com.magi.asistencia.ui.Tarjeta
import com.magi.asistencia.ui.Vacio
import com.magi.asistencia.ui.coincide
import com.magi.asistencia.ui.segun

private val TecladoPassword = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)

@Composable
fun PantallaDocentes() {
    val carga = cargaDe("docentes") { Api.docentes() }
    val busca = rememberTextFieldState()
    var alta by remember { mutableStateOf(false) }
    var elegido by remember { mutableStateOf<Docente?>(null) }
    Pantalla(
        "Docentes", carga.datos?.let { "${it.size} personas" }, carga,
        accion = { Boton("Dar de alta", icono = Iconos.Anadir) { alta = true } },
    ) {
        item { Campo("Buscar por nombre o DNI", busca, Modifier.padding(bottom = 16.dp), icono = Iconos.Buscar) }
        segun(carga) { todos ->
            val lista = todos.filter { coincide("${it.nombre} ${it.dni}", busca.text) }
            item {
                Tarjeta {
                    if (lista.isEmpty()) Vacio("Nadie coincide con la búsqueda")
                    lista.forEachIndexed { i, docente ->
                        if (i > 0) Raya()
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable(onClickLabel = "Poner contraseña nueva") { elegido = docente }
                                .heightIn(min = 60.dp).padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(docente.nombre, style = MaterialTheme.typography.titleMedium)
                                Apagado(docente.dni)
                            }
                            Icon(Iconos.Llave, null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
    if (alta) Alta({ alta = false }) { carga.cargar() }
    elegido?.let { PasswordNueva(it) { elegido = null } }
}

@Composable
private fun Alta(alCerrar: () -> Unit, alCrear: () -> Unit) {
    val dni = rememberTextFieldState()
    val nombre = rememberTextFieldState()
    val apellidos = rememberTextFieldState()
    val password = remember { TextFieldState() }
    val envio = viewModel<Envio>(key = "alta")
    val nombres = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Next)
    Dialogo("Dar de alta", { envio.error = null; alCerrar() }) {
        Campo("DNI o NIE", dni, teclado = KeyboardOptions(KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Next))
        Campo("Nombre", nombre, teclado = nombres)
        Campo("Apellidos", apellidos, teclado = nombres)
        Campo("Contraseña (8 caracteres o más)", password, teclado = TecladoPassword, secreto = true)
        Fallo(envio.error)
        Boton("Crear cuenta", Modifier.fillMaxWidth(), cargando = envio.enviando) {
            envio.enviar {
                fun TextFieldState.limpio() = text.trim().toString()
                Api.crearDocente(DocenteNuevo(dni.limpio(), nombre.limpio(), apellidos.limpio(), password.text.toString()))
                avisos.send("Cuenta creada")
                alCrear()
                alCerrar()
            }
        }
    }
}

@Composable
private fun PasswordNueva(docente: Docente, alCerrar: () -> Unit) {
    val password = remember { TextFieldState() }
    val envio = viewModel<Envio>(key = "password")
    Dialogo("Contraseña nueva", { envio.error = null; alCerrar() }) {
        Apagado("Para ${docente.nombre}. Se cerrará su sesión donde la tenga abierta.", estilo = MaterialTheme.typography.bodyLarge)
        Campo("Contraseña (8 caracteres o más)", password, teclado = TecladoPassword, secreto = true)
        Fallo(envio.error)
        Boton("Guardar", Modifier.fillMaxWidth(), cargando = envio.enviando) {
            envio.enviar {
                Api.passwordDocente(docente.dni, password.text.toString())
                avisos.send("Contraseña cambiada")
                alCerrar()
            }
        }
    }
}
