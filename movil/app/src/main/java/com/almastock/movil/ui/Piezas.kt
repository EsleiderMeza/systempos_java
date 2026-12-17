package com.almastock.movil.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almastock.movil.datos.EstadoStock
import com.almastock.movil.datos.Movimiento
import com.almastock.movil.datos.Producto
import com.almastock.movil.datos.ResumenInventario
import com.almastock.movil.datos.TipoMovimiento
import java.text.NumberFormat
import java.util.Locale

/** Piezas visuales reutilizables, con el mismo estilo de la web y el escritorio. */

internal val MONEDA: NumberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).apply {
    maximumFractionDigits = 0
}

private val MESES = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

/** "2026-12-17T01:32:29" → "17 dic 2026, 01:32". */
internal fun fechaCorta(iso: String?): String {
    if (iso == null || iso.length < 16) return iso.orEmpty()
    val mes = iso.substring(5, 7).toIntOrNull()?.let { MESES.getOrNull(it - 1) } ?: return iso
    return "${iso.substring(8, 10).trimStart('0')} $mes ${iso.substring(0, 4)}, ${iso.substring(11, 16)}"
}

@Composable
internal fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Colores.Superficie,
        border = BorderStroke(1.dp, Colores.Borde),
    ) { contenido() }
}

@Composable
internal fun Marca(tamano: Dp) {
    Box(
        Modifier.size(tamano).clip(RoundedCornerShape(12.dp)).background(Colores.Acento),
        contentAlignment = Alignment.Center,
    ) { Text("A", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
}

@Composable
internal fun Encabezado(titulo: String, subtitulo: String, acciones: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Colores.Texto)
            Text(subtitulo, color = Colores.TextoSuave)
        }
        acciones()
    }
}

@Composable
internal fun TituloSeccion(texto: String) {
    Text(texto, fontWeight = FontWeight.Bold, color = Colores.Texto, modifier = Modifier.padding(top = 8.dp))
}

@Composable
internal fun Kpi(titulo: String, valor: String, punto: Color, modifier: Modifier) {
    Tarjeta(modifier) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(punto))
                Spacer(Modifier.width(8.dp))
                Text(titulo, color = Colores.TextoSuave, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            Text(valor, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Colores.Texto, maxLines = 1)
        }
    }
}

@Composable
internal fun Indicadores(r: ResumenInventario) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Kpi("Productos activos", r.totalProductos.toString(), Colores.PuntoAzul, Modifier.weight(1f))
            Kpi("Stock bajo", r.productosStockBajo.toString(), Colores.PuntoAmbar, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Kpi("Agotados", r.productosSinStock.toString(), Colores.PuntoRojo, Modifier.weight(1f))
            Kpi("Valor en bodega", MONEDA.format(r.valorCosto), Colores.PuntoVerde, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun FilaProducto(p: Producto, alTocar: () -> Unit) {
    Tarjeta(Modifier.fillMaxWidth().clickable(onClick = alTocar)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.nombre, fontWeight = FontWeight.SemiBold,
                    color = if (p.estaActivo) Colores.Texto else Colores.TextoSuave)
                Text(listOfNotNull(p.codigo, p.proveedor?.nombre, "mínimo ${p.stockMinimo ?: "-"}").joinToString(" · "),
                    color = Colores.TextoSuave, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("${p.stock ?: 0}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Colores.Texto)
                EtiquetaEstado(p.estado)
            }
        }
    }
}

@Composable
internal fun EtiquetaEstado(estado: EstadoStock) = when (estado) {
    EstadoStock.OK -> Pill("OK", Colores.VerdeSuave, Colores.Verde)
    EstadoStock.STOCK_BAJO -> Pill("Stock bajo", Colores.AmbarSuave, Colores.Ambar)
    EstadoStock.AGOTADO -> Pill("Agotado", Colores.RojoSuave, Colores.Rojo)
    EstadoStock.INACTIVO -> Pill("Inactivo", Color(0xFFF3F4F6), Color(0xFF4B5563))
}

@Composable
internal fun PillTipo(tipo: TipoMovimiento) = when (tipo) {
    TipoMovimiento.ENTRADA -> Pill("Entrada", Colores.VerdeSuave, Colores.Verde)
    TipoMovimiento.SALIDA -> Pill("Salida", Colores.RojoSuave, Colores.Rojo)
    TipoMovimiento.AJUSTE -> Pill("Ajuste", Colores.AcentoSuave, Colores.Acento)
}

@Composable
internal fun FilaMovimiento(m: Movimiento, mostrarProducto: Boolean, alTocar: (() -> Unit)? = null) {
    val modifier = Modifier.fillMaxWidth().let { if (alTocar != null) it.clickable(onClick = alTocar) else it }
    Tarjeta(modifier) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PillTipo(m.tipo)
                    Spacer(Modifier.width(8.dp))
                    Text(m.motivoEtiqueta ?: "—", fontWeight = FontWeight.SemiBold, color = Colores.Texto, fontSize = 14.sp)
                }
                if (mostrarProducto && m.producto != null) {
                    Text(m.producto.nombre, color = Colores.Texto, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
                if (!m.motivo.isNullOrBlank()) {
                    Text(m.motivo, color = Colores.TextoSuave, fontSize = 12.sp)
                }
                Text(listOfNotNull(fechaCorta(m.fecha), m.usuario, m.referencia).joinToString(" · "),
                    color = Colores.TextoSuave, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                val signo = when (m.tipo) { TipoMovimiento.ENTRADA -> "+"; TipoMovimiento.SALIDA -> "−"; else -> "=" }
                Text("$signo${m.cantidad}", fontWeight = FontWeight.Bold, color = Colores.Texto)
                Text("${m.stockAnterior} → ${m.stockResultante}", color = Colores.TextoSuave, fontSize = 12.sp)
            }
        }
    }
}

@Composable
internal fun Campo(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit,
    marcador: String = "",
    esClave: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text,
    habilitado: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(vertical = 5.dp)) {
        Text(etiqueta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF374151))
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = valor, onValueChange = alCambiar, singleLine = true, enabled = habilitado,
            placeholder = { if (marcador.isNotEmpty()) Text(marcador) },
            visualTransformation = if (esClave) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            shape = RoundedCornerShape(12.dp), colors = coloresCampo(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Lista desplegable con el mismo aspecto de los campos de texto. */
@Composable
internal fun <T> Selector(
    etiqueta: String,
    opciones: List<T>,
    elegido: T?,
    texto: (T) -> String,
    alElegir: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var abierto by remember { mutableStateOf(false) }
    Column(modifier.padding(vertical = 5.dp)) {
        Text(etiqueta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF374151))
        Spacer(Modifier.height(4.dp))
        Box {
            OutlinedTextField(
                value = elegido?.let(texto).orEmpty(), onValueChange = {}, readOnly = true, singleLine = true,
                trailingIcon = { Text("▾", color = Colores.TextoSuave) },
                shape = RoundedCornerShape(12.dp), colors = coloresCampo(),
                modifier = Modifier.fillMaxWidth(),
            )
            Box(Modifier.matchParentSize().clip(RoundedCornerShape(12.dp)).clickable { abierto = true })
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                opciones.forEach { opcion ->
                    DropdownMenuItem(text = { Text(texto(opcion)) }, onClick = {
                        alElegir(opcion)
                        abierto = false
                    })
                }
            }
        }
    }
}

/** Botones excluyentes tipo pestaña. */
@Composable
internal fun <T> Segmentado(opciones: List<T>, elegido: T, texto: (T) -> String, alElegir: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        opciones.forEachIndexed { i, opcion ->
            SegmentedButton(
                selected = elegido == opcion, onClick = { alElegir(opcion) },
                shape = SegmentedButtonDefaults.itemShape(i, opciones.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = Colores.AcentoSuave, activeContentColor = Colores.Acento),
            ) { Text(texto(opcion), fontSize = 12.sp, maxLines = 1) }
        }
    }
}

@Composable
internal fun coloresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Colores.Acento, unfocusedBorderColor = Colores.Borde,
    focusedContainerColor = Colores.Superficie, unfocusedContainerColor = Colores.Superficie,
    disabledContainerColor = Color(0xFFF9FAFB), disabledBorderColor = Colores.Borde,
)

@Composable
internal fun BotonPrimario(texto: String, enabled: Boolean = true, modifier: Modifier = Modifier.fillMaxWidth(), alPulsar: () -> Unit) {
    Button(
        onClick = alPulsar, enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Colores.Acento),
        modifier = modifier.height(48.dp),
    ) { Text(texto, fontWeight = FontWeight.Bold) }
}

@Composable
internal fun BotonSecundario(texto: String, color: Color = Colores.Texto, modifier: Modifier = Modifier, alPulsar: () -> Unit) {
    OutlinedButton(
        onClick = alPulsar, shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Colores.Borde), modifier = modifier.height(48.dp),
    ) { Text(texto, color = color, fontWeight = FontWeight.SemiBold) }
}

@Composable
internal fun Vacio(texto: String) {
    Text(texto, color = Color(0xFF9CA3AF), modifier = Modifier.fillMaxWidth().padding(24.dp))
}

@Composable
internal fun Volver(alPulsar: () -> Unit) {
    TextButton(onClick = alPulsar, contentPadding = PaddingValues(0.dp)) { Text("← Volver") }
}
