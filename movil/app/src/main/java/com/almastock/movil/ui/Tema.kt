package com.almastock.movil.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Paleta compartida con la web y el escritorio. */
object Colores {
    val Acento = Color(0xFF4F46E5)
    val AcentoSuave = Color(0xFFEEF2FF)
    val Fondo = Color(0xFFF6F7FB)
    val Superficie = Color.White
    val Texto = Color(0xFF111827)
    val TextoSuave = Color(0xFF6B7280)
    val Borde = Color(0xFFE5E7EB)
    val Verde = Color(0xFF047857); val VerdeSuave = Color(0xFFECFDF5)
    val Ambar = Color(0xFFB45309); val AmbarSuave = Color(0xFFFFFBEB)
    val Rojo = Color(0xFFB91C1C); val RojoSuave = Color(0xFFFEF2F2)
    val PuntoAzul = Color(0xFF4F46E5); val PuntoAmbar = Color(0xFFF59E0B)
    val PuntoRojo = Color(0xFFEF4444); val PuntoVerde = Color(0xFF10B981)
}

private val esquema = lightColorScheme(
    primary = Colores.Acento,
    onPrimary = Color.White,
    primaryContainer = Colores.AcentoSuave,
    onPrimaryContainer = Colores.Acento,
    secondaryContainer = Colores.AcentoSuave,
    onSecondaryContainer = Colores.Acento,
    background = Colores.Fondo,
    surface = Colores.Fondo,
    surfaceContainer = Colores.Superficie,
    surfaceContainerHigh = Colores.Superficie,
    onSurface = Colores.Texto,
    onSurfaceVariant = Colores.TextoSuave,
    outline = Colores.Borde,
    outlineVariant = Colores.Borde,
)

private val formas = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
)

@Composable
fun TemaAlmaStock(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, shapes = formas, content = contenido)
}

/** Etiqueta redondeada de color, igual que en la web y el escritorio. */
@Composable
fun Pill(texto: String, fondo: Color, color: Color) {
    Text(
        texto.uppercase(),
        color = color,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}
