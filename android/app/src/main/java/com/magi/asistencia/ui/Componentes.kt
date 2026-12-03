package com.magi.asistencia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.magi.asistencia.datos.Carga
import java.text.Normalizer

/** Una pantalla: título, contenido que se desplaza y, si hay [carga], datos frescos al entrar o al tirar hacia abajo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Pantalla(
    titulo: String,
    detalle: String? = null,
    carga: Carga<*>? = null,
    filtro: Any? = null,
    accion: (@Composable () -> Unit)? = null,
    contenido: LazyListScope.() -> Unit,
) {
    if (carga != null) LifecycleResumeEffect(carga, filtro) {
        carga.cargar()
        onPauseOrDispose {}
    }
    val bordes = WindowInsets.safeDrawing.asPaddingValues()
    val lista: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize().imePadding(), Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxSize().difuminado(bordes.calculateTopPadding(), bordes.calculateBottomPadding()),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = bordes.calculateTopPadding() + 20.dp, bottom = bordes.calculateBottomPadding() + 104.dp,
                ),
            ) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 18.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(titulo, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
                            if (detalle != null) Apagado(detalle, Modifier.padding(top = 2.dp), MaterialTheme.typography.bodyLarge)
                        }
                        accion?.invoke()
                    }
                }
                contenido()
            }
        }
    }
    if (carga == null) lista()
    else PullToRefreshBox(carga.refrescando, { carga.cargar(aMano = true) }, Modifier.fillMaxSize()) { lista() }
}

/** La lista se desvanece antes de llegar al reloj del móvil y por debajo de la barra. */
private fun Modifier.difuminado(arriba: Dp, abajo: Dp) = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val alto = arriba.toPx() + 10.dp.toPx()
    drawRect(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black, endY = alto), size = size.copy(height = alto), blendMode = BlendMode.DstIn)
    val fin = size.height - abajo.toPx()
    drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), fin - 60.dp.toPx(), fin - 24.dp.toPx()), Offset(0f, fin - 60.dp.toPx()), blendMode = BlendMode.DstIn)
}

/** Esperando, error con reintento o los datos. */
fun <T> LazyListScope.segun(carga: Carga<T>, contenido: LazyListScope.(T) -> Unit) {
    val datos = carga.datos
    val error = carga.error
    when {
        datos != null -> contenido(datos)
        error != null -> item {
            Vacio(error) { Boton("Reintentar", principal = false, icono = null) { carga.cargar() } }
        }
        else -> item { Esperando() }
    }
}

@Composable
fun Esperando() = Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) {
    CircularProgressIndicator(
        Modifier.size(28.dp).semantics { contentDescription = "Cargando" },
        color = MaterialTheme.colorScheme.onSurfaceVariant, strokeWidth = 3.dp,
    )
}

@Composable
fun Vacio(titulo: String, detalle: String? = null, accion: (@Composable () -> Unit)? = null) = Column(
    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
    Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    if (detalle != null) Apagado(detalle, alineado = TextAlign.Center)
    if (accion != null) Box(Modifier.padding(top = 10.dp)) { accion() }
}

@Composable
fun Apagado(texto: String, modifier: Modifier = Modifier, estilo: TextStyle = MaterialTheme.typography.bodyMedium, alineado: TextAlign? = null) =
    Text(texto, modifier, MaterialTheme.colorScheme.onSurfaceVariant, style = estilo, textAlign = alineado)

/** Error de un formulario. Se lee en voz alta al aparecer. */
@Composable
fun Fallo(texto: String?) {
    if (texto != null) Text(
        texto, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall,
    )
}

@Composable
fun Tarjeta(modifier: Modifier = Modifier, dentro: Dp = 0.dp, contenido: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.padding(bottom = 16.dp).fillMaxWidth().cristal().clip(RoundedCornerShape(20.dp)).then(modifier).padding(dentro), content = contenido)

@Composable
fun Raya() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

/** Título de un bloque dentro de una tarjeta o de un día en una lista. */
@Composable
fun Rotulo(texto: String, modifier: Modifier = Modifier) =
    Text(texto, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)

@Composable
fun RotuloDia(fecha: String) =
    Apagado(dia(fecha), Modifier.padding(start = 6.dp, bottom = 8.dp).semantics { heading() }, MaterialTheme.typography.titleSmall)

/** Amarillo = te toca. Lo demás va con botón suave. */
@Composable
fun Boton(
    texto: String,
    modifier: Modifier = Modifier,
    principal: Boolean = true,
    cargando: Boolean = false,
    activo: Boolean = true,
    icono: ImageVector? = null,
    alPulsar: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    Button(
        onClick = { if (!cargando) alPulsar() },
        modifier = modifier.heightIn(min = 48.dp),
        enabled = activo,
        shape = CircleShape,
        border = if (principal) null else BorderStroke(1.dp, colores.outlineVariant),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (principal) Amarillo else colores.surfaceVariant,
            contentColor = if (principal) Tinta else colores.onSurface,
            disabledContainerColor = if (principal) Amarillo.copy(alpha = 0.35f) else colores.surfaceVariant,
            disabledContentColor = colores.onSurface.copy(alpha = 0.5f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    ) {
        if (cargando || icono != null) {
            if (cargando) CircularProgressIndicator(Modifier.size(18.dp), color = Tinta.takeIf { principal } ?: colores.onSurface, strokeWidth = 2.dp)
            else Icon(icono!!, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(texto, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** Opciones excluyentes en pastillas. */
@Composable
fun <T> Opciones(etiqueta: String, opciones: List<Pair<T, String>>, elegida: T, alElegir: (T) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val colores = MaterialTheme.colorScheme
    Apagado(etiqueta, estilo = MaterialTheme.typography.titleSmall)
    FlowRow(Modifier.selectableGroup(), Arrangement.spacedBy(7.dp), Arrangement.spacedBy(7.dp)) {
        for ((valor, texto) in opciones) {
            val esta = valor == elegida
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (esta) colores.primary else colores.surfaceVariant)
                    .border(1.dp, if (esta) Color.Transparent else colores.outlineVariant, CircleShape)
                    .selectable(esta, role = Role.RadioButton) { alElegir(valor) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 13.dp),
                Alignment.Center,
            ) {
                Text(texto, color = if (esta) colores.onPrimary else colores.onSurface, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Campo con la etiqueta fija encima. Con [secreto] oculta lo escrito y ofrece enseñarlo. */
@Composable
fun Campo(
    etiqueta: String,
    estado: TextFieldState,
    modifier: Modifier = Modifier,
    teclado: KeyboardOptions = KeyboardOptions.Default,
    secreto: Boolean = false,
    icono: ImageVector? = null,
    alAcabar: (() -> Unit)? = null,
) {
    val colores = MaterialTheme.colorScheme
    val toques = remember { MutableInteractionSource() }
    val enfocado by toques.collectIsFocusedAsState()
    var visible by remember { mutableStateOf(false) }
    val letra = MaterialTheme.typography.bodyLarge.copy(colores.onSurface)
    val caja = TextFieldDecorator { texto ->
        CajaCampo(enfocado) {
            if (icono != null) Icon(icono, null, Modifier.padding(end = 10.dp).size(20.dp), colores.onSurfaceVariant)
            Box(Modifier.weight(1f).padding(vertical = 14.dp)) { texto() }
            if (secreto) IconButton({ visible = !visible }) {
                Icon(if (visible) Iconos.Ocultar else Iconos.Ver, if (visible) "Ocultar contraseña" else "Ver contraseña", Modifier.size(20.dp), colores.onSurfaceVariant)
            }
        }
    }
    val accion = alAcabar?.let { hacer -> KeyboardActionHandler { hacer() } }
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Apagado(etiqueta, Modifier.clearAndSetSemantics {}, MaterialTheme.typography.titleSmall) // ya la dice el campo
        val campo = Modifier.fillMaxWidth().semantics { contentDescription = etiqueta }
        if (secreto) BasicSecureTextField(
            estado, campo, textStyle = letra, keyboardOptions = teclado, onKeyboardAction = accion,
            interactionSource = toques, cursorBrush = SolidColor(colores.onSurface), decorator = caja,
            textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
            textObfuscationCharacter = '●',
        ) else BasicTextField(
            estado, campo, textStyle = letra, keyboardOptions = teclado, onKeyboardAction = accion,
            lineLimits = TextFieldLineLimits.SingleLine, interactionSource = toques,
            cursorBrush = SolidColor(colores.onSurface), decorator = caja,
        )
    }
}

@Composable
private fun CajaCampo(enfocado: Boolean, modifier: Modifier = Modifier, contenido: @Composable RowScope.() -> Unit) {
    val colores = MaterialTheme.colorScheme
    val forma = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(colores.surfaceVariant)
            .border(if (enfocado) 2.dp else 1.dp, if (enfocado) colores.secondary else colores.outlineVariant, forma)
            .then(modifier)
            .heightIn(min = 50.dp)
            .padding(start = 14.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically, content = contenido,
    )
}

/** Parece un campo, pero al tocarlo pasa otra cosa: un calendario, una lista… */
@Composable
fun CampoPulsable(etiqueta: String, valor: String, icono: ImageVector, modifier: Modifier = Modifier, alPulsar: () -> Unit) =
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Apagado(etiqueta, estilo = MaterialTheme.typography.titleSmall)
        CajaCampo(false, Modifier.clickable(role = Role.Button, onClickLabel = "Cambiar ${etiqueta.lowercase()}", onClick = alPulsar)) {
            Text(valor, Modifier.weight(1f).padding(vertical = 14.dp), style = MaterialTheme.typography.bodyLarge)
            Icon(icono, null, Modifier.padding(horizontal = 12.dp).size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

/** Elegir uno de una lista, con buscador si es larga. Sin [ninguno], hay que elegir algo. */
@Composable
fun <T> Selector(
    etiqueta: String, opciones: List<T>, elegida: T?, texto: (T) -> String,
    modifier: Modifier = Modifier, ninguno: String? = null, alElegir: (T?) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    CampoPulsable(etiqueta, elegida?.let(texto) ?: ninguno ?: "Elige", Iconos.Abajo, modifier) { abierto = true }
    if (!abierto) return
    val busca = rememberTextFieldState()
    val visibles = opciones.filter { coincide(texto(it), busca.text) }
    Dialogo(etiqueta, { abierto = false }, desplazable = false) {
        if (opciones.size > 10) Campo("Buscar", busca, icono = Iconos.Buscar)
        LazyColumn(Modifier.weight(1f, fill = false)) {
            val todas = if (ninguno != null && busca.text.isEmpty()) listOf(null) + visibles else visibles
            items(todas) { opcion ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .selectable(opcion == elegida, role = Role.RadioButton) { alElegir(opcion); abierto = false }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(opcion?.let(texto) ?: ninguno.orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (opcion == elegida) Icon(Iconos.Hecho, null, Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Busca sin distinguir acentos ni mayúsculas. */
fun coincide(texto: String, busca: CharSequence): Boolean {
    fun llano(t: CharSequence) = Normalizer.normalize(t, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()
    return llano(texto).contains(llano(busca.trim()))
}

@Composable
fun Dialogo(titulo: String, alCerrar: () -> Unit, desplazable: Boolean = true, contenido: @Composable ColumnScope.() -> Unit) =
    Dialog(alCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(20.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .flotante(24.dp)
                .then(if (desplazable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(22.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            Text(titulo, Modifier.semantics { heading() }, MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall)
            contenido()
        }
    }

/** Pregunta antes de hacer algo. */
@Composable
fun Pregunta(titulo: String, texto: String, si: String, no: String, cargando: Boolean, alCerrar: () -> Unit, alAceptar: () -> Unit) =
    Dialogo(titulo, alCerrar) {
        Apagado(texto, estilo = MaterialTheme.typography.bodyLarge)
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp, Alignment.End), Arrangement.spacedBy(8.dp)) {
            Boton(no, principal = false, alPulsar = alCerrar)
            Boton(si, cargando = cargando, alPulsar = alAceptar)
        }
    }
