package com.magi.asistencia.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Iconos de trazo, en una rejilla de 24. */
object Iconos {
    val Inicio = trazo("M4 11L12 4L20 11V18.5A1.5 1.5 0 0 1 18.5 20H5.5A1.5 1.5 0 0 1 4 18.5Z M9.5 20V14H14.5V20")
    val Guardias = trazo("M12 3L19.5 6V11.5C19.5 16 16.4 19.4 12 21C7.6 19.4 4.5 16 4.5 11.5V6Z M8.8 12L11.1 14.3L15.3 9.8")
    val Historial = trazo("M3.5 12A8.5 8.5 0 1 0 6.2 5.8L3.5 8.3 M3.5 3.8V8.3H8 M12 7.5V12L15 14")
    val Informes = trazo("M5 20V13 M12 20V4 M19 20V9")
    val Ausencia = trazo("M6 5H18A2 2 0 0 1 20 7V18A2 2 0 0 1 18 20H6A2 2 0 0 1 4 18V7A2 2 0 0 1 6 5Z M4 10H20 M8 3V6.5 M16 3V6.5 M10 13L14 17 M14 13L10 17")
    val Calendario = trazo("M6 5H18A2 2 0 0 1 20 7V18A2 2 0 0 1 18 20H6A2 2 0 0 1 4 18V7A2 2 0 0 1 6 5Z M4 10H20 M8 3V6.5 M16 3V6.5")
    val Docentes = trazo("M9 11.5A3.75 3.75 0 1 0 9 4A3.75 3.75 0 0 0 9 11.5Z M2.5 20C2.5 16.6 5.2 14.5 9 14.5S15.5 16.6 15.5 20 M16 4.4A3.75 3.75 0 0 1 16 11.1 M18 14.9C20.2 15.6 21.5 17.4 21.5 20")
    val Perfil = trazo("M12 11.5A4 4 0 1 0 12 3.5A4 4 0 0 0 12 11.5Z M4.5 20.5C4.5 16.9 7.6 14.8 12 14.8S19.5 16.9 19.5 20.5")
    val Ayuda = trazo("M12 21A9 9 0 1 0 12 3A9 9 0 0 0 12 21Z M9.4 9.4C9.6 7.9 10.6 7 12 7C13.6 7 14.7 8 14.7 9.4C14.7 11.4 12 11.5 12 13.4 M12 16.7V16.71")
    val Mas = trazo("M5.5 12H5.51 M12 12H12.01 M18.5 12H18.51", grosor = 3f)
    val Buscar = trazo("M11 18A7 7 0 1 0 11 4A7 7 0 0 0 11 18Z M16.2 16.2L20.5 20.5")
    val Atras = trazo("M19.5 12H5 M11 5.5L4.5 12L11 18.5")
    val Anadir = trazo("M12 5V19 M5 12H19")
    val Abajo = trazo("M6 9.5L12 15.5L18 9.5")
    val Sigue = trazo("M9.5 6L15.5 12L9.5 18")
    val Hecho = trazo("M5 12.5L9.8 17.3L19 7.5")
    val Aviso = trazo("M12 21A9 9 0 1 0 12 3A9 9 0 0 0 12 21Z M12 7.5V12.5 M12 16.2V16.21")
    val Ver = trazo("M2.5 12C6.5 5.5 17.5 5.5 21.5 12C17.5 18.5 6.5 18.5 2.5 12Z M12 14.8A2.8 2.8 0 1 0 12 9.2A2.8 2.8 0 0 0 12 14.8Z")
    val Ocultar = trazo("M2.5 10C6.5 16 17.5 16 21.5 10 M6.5 14L5 16.8 M12 14.6V18 M17.5 14L19 16.8")
    val Llave = trazo("M8 20A4 4 0 1 0 8 12A4 4 0 0 0 8 20Z M10.9 13.1L19.5 4.5 M16 8L19 11")
    val Documento = trazo("M14 3.5H7A2 2 0 0 0 5 5.5V18.5A2 2 0 0 0 7 20.5H17A2 2 0 0 0 19 18.5V8.5Z M14 3.5V8.5H19 M9 13H15 M9 16.5H13")
    val Salir = trazo("M10 4H6A2 2 0 0 0 4 6V18A2 2 0 0 0 6 20H10 M15.5 7.5L20 12L15.5 16.5 M20 12H9.5")

    private fun trazo(camino: String, grosor: Float = 1.9f) = ImageVector.Builder(
        defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(
        addPathNodes(camino),
        stroke = SolidColor(Color.Black), strokeLineWidth = grosor,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()
}
