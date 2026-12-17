package com.almastock.movil.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almastock.movil.datos.TipoMovimiento

/** Reportes: qué entró, qué salió y por qué, con opción de compartir el CSV. */
@Composable
internal fun PantallaReportes(estado: EstadoUi, vm: InventarioViewModel) = Lista {
    item {
        Volver { vm.irA(Seccion.MAS) }
        Encabezado("Reportes", "Qué entró, qué salió y por qué")
    }
    item {
        Segmentado(listOf(7, 30, 90), estado.diasReporte, { "Últimos $it días" }, vm::cambiarPeriodo)
    }
    val r = estado.reporte
    if (r == null) {
        item { Vacio("Cargando reporte…") }
        return@Lista
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi("Movimientos", "${r.totalMovimientos}", Colores.PuntoAzul, Modifier.weight(1f))
                Kpi("Ajustes", "${r.ajustes}", Colores.PuntoAmbar, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi("Entraron", "${r.unidadesEntrada}", Colores.PuntoVerde, Modifier.weight(1f))
                Kpi("Salieron", "${r.unidadesSalida}", Colores.PuntoRojo, Modifier.weight(1f))
            }
        }
    }
    item {
        TablaTarjeta("Movimientos por motivo", listOf("Motivo", "Mov.", "Unid."),
            r.porMotivo.map { listOf(it.motivo, "${it.movimientos}", "${it.unidades}") },
            pill = r.porMotivo.map { runCatching { TipoMovimiento.valueOf(it.tipo) }.getOrNull() })
    }
    item {
        TablaTarjeta("Productos con más movimiento", listOf("Producto", "Entr.", "Sal."),
            r.productosMasMovidos.map { listOf(it.nombre, "${it.entradas}", "${it.salidas}") })
    }
    item {
        TablaTarjeta("Valor por proveedor", listOf("Proveedor", "Prod.", "Valor"),
            r.valorPorProveedor.map { listOf(it.proveedor, "${it.productos}", MONEDA.format(it.valor)) })
    }
    item { BotonSecundario("Compartir CSV", modifier = Modifier.fillMaxWidth(), alPulsar = vm::exportarCsv) }
}

@Composable
private fun TablaTarjeta(
    titulo: String,
    columnas: List<String>,
    filas: List<List<String>>,
    pill: List<TipoMovimiento?> = emptyList(),
) {
    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, fontWeight = FontWeight.Bold, color = Colores.Texto)
            Spacer(Modifier.height(8.dp))
            Row {
                columnas.forEachIndexed { i, c ->
                    Text(c.uppercase(), color = Colores.TextoSuave, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(if (i == 0) 2.2f else 1f))
                }
            }
            if (filas.isEmpty()) Vacio("Sin movimientos en el periodo")
            filas.forEachIndexed { indice, fila ->
                HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(2.2f), verticalAlignment = Alignment.CenterVertically) {
                        pill.getOrNull(indice)?.let {
                            PillTipo(it)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(fila[0], color = Colores.Texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    fila.drop(1).forEach { Text(it, color = Colores.Texto, modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}
