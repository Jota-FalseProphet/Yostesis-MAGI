package com.magi.asistencia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.magi.asistencia.datos.Cuenta
import com.magi.asistencia.datos.Usuario
import com.magi.asistencia.datos.avisos
import com.magi.asistencia.pantallas.Login
import com.magi.asistencia.pantallas.PantallaAusencia
import com.magi.asistencia.pantallas.PantallaAyuda
import com.magi.asistencia.pantallas.PantallaDocentes
import com.magi.asistencia.pantallas.PantallaGuardias
import com.magi.asistencia.pantallas.PantallaHistorial
import com.magi.asistencia.pantallas.PantallaInformes
import com.magi.asistencia.pantallas.PantallaInicio
import com.magi.asistencia.pantallas.PantallaPerfil
import com.magi.asistencia.ui.Iconos
import com.magi.asistencia.ui.Pantalla
import com.magi.asistencia.ui.Raya
import com.magi.asistencia.ui.Tarjeta
import com.magi.asistencia.ui.TemaMagi
import com.magi.asistencia.ui.esOscuro
import com.magi.asistencia.ui.flotante
import com.magi.asistencia.ui.fondo

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cuenta.preparar(applicationContext)
        setContent {
            TemaMagi {
                val oscuro = esOscuro()
                LaunchedEffect(oscuro) { enableEdgeToEdge() } // los iconos del sistema siguen al tema
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                    Box(Modifier.fillMaxSize().fondo()) {
                        val usuario = Cuenta.usuario
                        if (usuario == null) Login() else {
                            // Cada sesión guarda sus datos aparte: al salir no queda en memoria nada de lo que vio.
                            val datos = remember(usuario.dni) {
                                object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
                            }
                            DisposableEffect(datos) { onDispose { datos.viewModelStore.clear() } }
                            CompositionLocalProvider(LocalViewModelStoreOwner provides datos) { Principal(usuario) }
                        }
                    }
                }
            }
        }
    }
}

enum class Destino(val texto: String, val icono: ImageVector) {
    Inicio("Inicio", Iconos.Inicio),
    Guardias("Guardias", Iconos.Guardias),
    Informes("Informes", Iconos.Informes),
    Historial("Historial", Iconos.Historial),
    Ausencia("Apuntar ausencia", Iconos.Ausencia),
    Docentes("Docentes", Iconos.Docentes),
    Perfil("Perfil", Iconos.Perfil),
    Ayuda("Ayuda", Iconos.Ayuda),
    Mas("Más", Iconos.Mas),
}

/** Cambia de pestaña. Si ya está debajo de la pantalla actual, vuelve a ella. */
private fun NavController.ir(destino: Destino) {
    if (popBackStack(destino.name, inclusive = false, saveState = true)) return
    navigate(destino.name) {
        popUpTo(Destino.Inicio.name) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun Principal(usuario: Usuario) {
    val nav = rememberNavController()
    val directos = if (usuario.admin) listOf(Destino.Inicio, Destino.Guardias, Destino.Informes, Destino.Mas)
    else listOf(Destino.Inicio, Destino.Guardias, Destino.Historial, Destino.Perfil)
    val mensajes = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { for (aviso in avisos) mensajes.showSnackbar(aviso) }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            nav, Destino.Inicio.name, Modifier.fillMaxSize(),
            enterTransition = { fadeIn() }, exitTransition = { fadeOut() },
        ) {
            composable(Destino.Inicio.name) { PantallaInicio(usuario) { nav.ir(Destino.Guardias) } }
            composable(Destino.Guardias.name) { PantallaGuardias(usuario) { nav.navigate(Destino.Ausencia.name) } }
            composable(Destino.Historial.name) { PantallaHistorial(usuario) }
            composable(Destino.Perfil.name) { PantallaPerfil(usuario) { nav.navigate(Destino.Ayuda.name) } }
            composable(Destino.Ayuda.name) { PantallaAyuda(usuario) { nav.navigate(it.name) } }
            if (usuario.admin) {
                composable(Destino.Informes.name) { PantallaInformes() }
                composable(Destino.Ausencia.name) { PantallaAusencia() }
                composable(Destino.Docentes.name) { PantallaDocentes() }
                composable(Destino.Mas.name) { Mas(Destino.entries - directos.toSet()) { nav.navigate(it.name) } }
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp).widthIn(max = 480.dp),
            Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally,
        ) {
            SnackbarHost(mensajes) {
                Text(
                    it.visuals.message, Modifier.flotante(24.dp).padding(horizontal = 20.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            val ruta = nav.currentBackStackEntryAsState().value?.destination?.route
            Barra(directos, directos.find { it.name == ruta } ?: directos.last()) { nav.ir(it) }
        }
    }
}

@Composable
private fun Barra(destinos: List<Destino>, actual: Destino, alElegir: (Destino) -> Unit) {
    val colores = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().flotante(24.dp).padding(6.dp).selectableGroup(), Arrangement.spacedBy(4.dp)) {
        for (destino in destinos) {
            val esta = destino == actual
            CompositionLocalProvider(LocalContentColor provides if (esta) colores.onPrimary else colores.onSurfaceVariant) {
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (esta) colores.primary else Color.Transparent)
                        .selectable(esta, role = Role.Tab) { alElegir(destino) }
                        .heightIn(min = 54.dp)
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    Arrangement.spacedBy(3.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
                ) {
                    Icon(destino.icono, null, Modifier.size(22.dp))
                    Text(destino.texto, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun Mas(destinos: List<Destino>, alElegir: (Destino) -> Unit) = Pantalla("Más") {
    item {
        Tarjeta {
            destinos.forEachIndexed { i, destino ->
                if (i > 0) Raya()
                Row(
                    Modifier.fillMaxWidth().clickable { alElegir(destino) }.heightIn(min = 60.dp).padding(horizontal = 18.dp),
                    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
                ) {
                    Icon(destino.icono, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(destino.texto, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Icon(Iconos.Sigue, null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
