package com.almastock.movil.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almastock.movil.datos.DatosProducto
import com.almastock.movil.datos.Motivo
import com.almastock.movil.datos.Producto
import com.almastock.movil.datos.Proveedor
import com.almastock.movil.datos.TipoMovimiento

private val AYUDAS = mapOf(
    TipoMovimiento.ENTRADA to "La cantidad se suma al stock.",
    TipoMovimiento.SALIDA to "La cantidad se descuenta del stock. No se puede sacar más de lo que hay.",
    TipoMovimiento.AJUSTE to "La cantidad es el nuevo stock total, por ejemplo después de un conteo físico.",
)

/** Detalle de un producto: registrar movimiento con motivo, editar, desactivar y ver su kardex. */
@Composable
internal fun PantallaProducto(estado: EstadoUi, vm: InventarioViewModel) {
    val producto = estado.productoSeleccionado ?: return
    var tipo by remember { mutableStateOf(TipoMovimiento.ENTRADA) }
    val motivos = estado.motivosDe(tipo)
    var motivo by remember(tipo, motivos) { mutableStateOf<Motivo?>(motivos.firstOrNull()) }
    var cantidad by remember { mutableStateOf("") }
    var referencia by remember { mutableStateOf("") }
    var detalle by remember { mutableStateOf("") }

    Lista {
        item {
            Volver { vm.seleccionar(null) }
            Text(producto.nombre, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Colores.Texto)
            Text(listOfNotNull("Código ${producto.codigo}", producto.proveedor?.nombre).joinToString(" · "),
                color = Colores.TextoSuave)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi("Stock actual", "${producto.stock ?: 0}", Colores.PuntoAzul, Modifier.weight(1f))
                Kpi("Mínimo", "${producto.stockMinimo ?: "-"}", Colores.PuntoAmbar, Modifier.weight(1f))
            }
        }
        if (producto.estaActivo) item {
            Tarjeta(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Registrar movimiento", fontWeight = FontWeight.Bold, color = Colores.Texto)
                    Spacer(Modifier.height(10.dp))
                    Segmentado(TipoMovimiento.entries, tipo, { it.texto() }) { tipo = it }
                    Text(AYUDAS.getValue(tipo), color = Colores.TextoSuave, fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp))
                    Selector("Motivo", motivos, motivo, { it.etiqueta }, { motivo = it })
                    Campo(if (tipo == TipoMovimiento.AJUSTE) "Nuevo stock total" else "Cantidad", cantidad,
                        { cantidad = it.filter(Char::isDigit) }, teclado = KeyboardType.Number)
                    Campo("Referencia (opcional)", referencia, { referencia = it.take(60) }, marcador = "Factura, remisión o acta")
                    Campo("Detalle (opcional)", detalle, { detalle = it.take(255) }, marcador = "Ej.: caja golpeada")
                    Spacer(Modifier.height(8.dp))
                    BotonPrimario("Registrar", enabled = !estado.cargando && cantidad.isNotBlank()) {
                        vm.registrarMovimiento(tipo, cantidad, motivo, referencia, detalle)
                        cantidad = ""
                        referencia = ""
                        detalle = ""
                    }
                }
            }
        } else item {
            Text("Este producto está desactivado: no admite movimientos, pero su historial se conserva.",
                color = Colores.TextoSuave)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonSecundario("Editar", modifier = Modifier.weight(1f)) {
                    vm.abrirFormulario(Formulario.ProductoForm(producto))
                }
                if (producto.estaActivo) {
                    BotonSecundario("Desactivar", color = Colores.Rojo, modifier = Modifier.weight(1f)) {
                        vm.cambiarEstado(producto, false)
                    }
                } else {
                    BotonSecundario("Activar", color = Colores.Acento, modifier = Modifier.weight(1f)) {
                        vm.cambiarEstado(producto, true)
                    }
                }
            }
        }
        item { TituloSeccion("Kardex") }
        if (estado.kardex.isEmpty()) item { Vacio("Sin movimientos registrados") }
        items(estado.kardex, key = { it.id }) { FilaMovimiento(it, mostrarProducto = false) }
    }
}

/** Crear o editar un producto. Al editar, el stock se muestra pero no se puede cambiar. */
@Composable
internal fun PantallaProductoForm(original: Producto?, estado: EstadoUi, vm: InventarioViewModel) {
    val sinProveedor = Proveedor(id = null, nombre = "Sin proveedor")
    val opciones = listOf(sinProveedor) + estado.proveedores
    var codigo by remember { mutableStateOf(original?.codigo.orEmpty()) }
    var nombre by remember { mutableStateOf(original?.nombre.orEmpty()) }
    var descripcion by remember { mutableStateOf(original?.descripcion.orEmpty()) }
    var proveedor by remember {
        mutableStateOf(opciones.firstOrNull { it.id != null && it.id == original?.proveedor?.id } ?: sinProveedor)
    }
    var minimo by remember { mutableStateOf((original?.stockMinimo ?: 5).toString()) }
    var costo by remember { mutableStateOf(original?.precioCompra?.let(::sinDecimales).orEmpty()) }
    var precio by remember { mutableStateOf(original?.precioVenta?.let(::sinDecimales).orEmpty()) }
    var stockInicial by remember { mutableStateOf("0") }

    Lista {
        item {
            Volver { vm.abrirFormulario(null) }
            Encabezado(if (original == null) "Nuevo producto" else "Editar producto",
                if (original == null) "Agrega un producto al catálogo" else "El stock solo cambia con movimientos")
        }
        item {
            Tarjeta(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Campo("Código", codigo, { codigo = it }, marcador = "7701001")
                    Campo("Nombre", nombre, { nombre = it }, marcador = "Arroz 500 g")
                    Campo("Descripción (opcional)", descripcion, { descripcion = it })
                    Selector("Proveedor", opciones, proveedor, { it.nombre }, { proveedor = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Campo("Costo unitario", costo, { costo = soloNumero(it) },
                            teclado = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        Campo("Precio de venta", precio, { precio = soloNumero(it) },
                            teclado = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Campo("Stock mínimo", minimo, { minimo = it.filter(Char::isDigit) },
                            teclado = KeyboardType.Number, modifier = Modifier.weight(1f))
                        if (original == null) {
                            Campo("Stock inicial", stockInicial, { stockInicial = it.filter(Char::isDigit) },
                                teclado = KeyboardType.Number, modifier = Modifier.weight(1f))
                        } else {
                            Campo("Stock actual", "${original.stock ?: 0}", {}, habilitado = false,
                                modifier = Modifier.weight(1f))
                        }
                    }
                    if (original == null) {
                        Text("El stock inicial queda en el kardex como una entrada por compra.",
                            color = Colores.TextoSuave, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    BotonPrimario(if (original == null) "Crear producto" else "Guardar cambios", enabled = !estado.cargando) {
                        val c = costo.toDoubleOrNull()
                        val p = precio.toDoubleOrNull()
                        if (c == null || p == null) {
                            vm.avisarError("Escriba el costo y el precio de venta (use punto para decimales)")
                            return@BotonPrimario
                        }
                        vm.guardarProducto(original?.id, DatosProducto(
                            codigo = codigo.trim(), nombre = nombre.trim(),
                            descripcion = descripcion.trim().ifBlank { null },
                            precioCompra = c, precioVenta = p,
                            stockMinimo = minimo.toIntOrNull() ?: 0,
                            proveedorId = proveedor.id,
                            stockInicial = if (original == null) stockInicial.toIntOrNull() ?: 0 else null,
                        ))
                    }
                }
            }
        }
    }
}

private fun sinDecimales(valor: Double): String =
    if (valor % 1.0 == 0.0) valor.toLong().toString() else valor.toString()

private fun soloNumero(texto: String): String = texto.filter { it.isDigit() || it == '.' }
