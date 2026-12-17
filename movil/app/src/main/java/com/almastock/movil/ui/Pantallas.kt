package com.almastock.movil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.almastock.movil.datos.EstadoStock
import com.almastock.movil.datos.Movimiento
import com.almastock.movil.datos.Producto
import com.almastock.movil.datos.ResumenInventario
import com.almastock.movil.datos.TipoMovimiento
import java.text.NumberFormat
import java.util.Locale

private val MONEDA: NumberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO")).apply {
    maximumFractionDigits = 0
}

/** Dirección del PC visto desde el emulador de Android. En un celular real use la IP del PC. */
private const val SERVIDOR_POR_DEFECTO = "http://10.0.2.2:8081"

@Composable
fun AppAlmaStock(vm: InventarioViewModel = viewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    var pestana by remember { mutableIntStateOf(0) }

    LaunchedEffect(estado.error, estado.mensaje) {
        val texto = estado.error ?: estado.mensaje
        if (texto != null) {
            avisos.showSnackbar(texto)
            vm.limpiarAvisos()
        }
    }

    val enLista = estado.usuario != null && estado.productoSeleccionado == null
    Scaffold(
        containerColor = Colores.Fondo,
        snackbarHost = { SnackbarHost(avisos) },
        bottomBar = {
            if (enLista) BarraInferior(pestana, estado.alertas.size) { pestana = it }
        },
    ) { relleno ->
        Box(Modifier.padding(relleno).fillMaxSize()) {
            when {
                estado.usuario == null -> PantallaLogin(estado.cargando, vm::iniciarSesion)
                estado.productoSeleccionado != null -> {
                    BackHandler { vm.seleccionar(null) }
                    PantallaProducto(estado, vm)
                }
                pestana == 0 -> PantallaInventario(estado, vm)
                else -> PantallaAlertas(estado, vm)
            }
            if (estado.cargando) {
                LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter), color = Colores.Acento)
            }
        }
    }
}

// ---------------- Login ----------------

@Composable
private fun PantallaLogin(cargando: Boolean, alIngresar: (String, String, String) -> Unit) {
    var servidor by remember { mutableStateOf(SERVIDOR_POR_DEFECTO) }
    var usuario by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Tarjeta(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp)) {
                Marca(46.dp)
                Spacer(Modifier.height(16.dp))
                Text("Bienvenido", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Colores.Texto)
                Text("Ingresa a AlmaStock, el inventario de tu almacén", color = Colores.TextoSuave)
                Spacer(Modifier.height(18.dp))
                Campo("Usuario", usuario, { usuario = it }, marcador = "demo")
                Campo("Contraseña", clave, { clave = it }, marcador = "••••••", esClave = true)
                Campo("Servidor", servidor, { servidor = it })
                Spacer(Modifier.height(10.dp))
                BotonPrimario("Ingresar", enabled = !cargando) { alIngresar(servidor, usuario, clave) }
            }
        }
    }
}

// ---------------- Inventario ----------------

@Composable
private fun PantallaInventario(estado: EstadoUi, vm: InventarioViewModel) {
    var busqueda by remember { mutableStateOf("") }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Encabezado("Inventario", "Hola, ${estado.usuario}", vm) }
        estado.resumen?.let { item { Indicadores(it) } }
        item {
            OutlinedTextField(
                value = busqueda, onValueChange = { busqueda = it; vm.buscar(it) },
                placeholder = { Text("Buscar por nombre o código…") },
                singleLine = true, shape = RoundedCornerShape(12.dp),
                colors = coloresCampo(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (estado.productos.isEmpty()) item { Vacio("No hay productos para mostrar") }
        items(estado.productos, key = { it.id }) { FilaProducto(it) { vm.seleccionar(it) } }
    }
}

@Composable
private fun PantallaAlertas(estado: EstadoUi, vm: InventarioViewModel) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Encabezado("Alertas de stock", "Productos que necesitan reposición", vm) }
        if (estado.alertas.isEmpty()) item { Vacio("Todo en orden: ningún producto bajo el mínimo") }
        items(estado.alertas, key = { it.id }) { FilaProducto(it) { vm.seleccionar(it) } }
    }
}

@Composable
private fun Encabezado(titulo: String, subtitulo: String, vm: InventarioViewModel) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Colores.Texto)
            Text(subtitulo, color = Colores.TextoSuave)
        }
        TextButton(onClick = vm::recargar) { Text("Actualizar") }
        TextButton(onClick = vm::cerrarSesion) { Text("Salir", color = Colores.TextoSuave) }
    }
}

@Composable
private fun Indicadores(r: ResumenInventario) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Kpi("Productos", r.totalProductos.toString(), Colores.PuntoAzul, Modifier.weight(1f))
            Kpi("Stock bajo", r.productosStockBajo.toString(), Colores.PuntoAmbar, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Kpi("Agotados", r.productosSinStock.toString(), Colores.PuntoRojo, Modifier.weight(1f))
            Kpi("Valor", MONEDA.format(r.valorCosto), Colores.PuntoVerde, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Kpi(titulo: String, valor: String, punto: Color, modifier: Modifier) {
    Tarjeta(modifier) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(punto))
                Spacer(Modifier.width(8.dp))
                Text(titulo, color = Colores.TextoSuave, fontSize = 12.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(valor, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Colores.Texto, maxLines = 1)
        }
    }
}

@Composable
private fun FilaProducto(p: Producto, alTocar: () -> Unit) {
    Tarjeta(Modifier.fillMaxWidth().clickable(onClick = alTocar)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.nombre, fontWeight = FontWeight.SemiBold, color = Colores.Texto)
                Text("${p.codigo} · mínimo ${p.stockMinimo ?: "-"}", color = Colores.TextoSuave, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${p.stock ?: 0}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Colores.Texto)
                EtiquetaEstado(p.estado)
            }
        }
    }
}

@Composable
private fun EtiquetaEstado(estado: EstadoStock) = when (estado) {
    EstadoStock.OK -> Pill("OK", Colores.VerdeSuave, Colores.Verde)
    EstadoStock.STOCK_BAJO -> Pill("Stock bajo", Colores.AmbarSuave, Colores.Ambar)
    EstadoStock.AGOTADO -> Pill("Agotado", Colores.RojoSuave, Colores.Rojo)
}

// ---------------- Detalle del producto ----------------

@Composable
private fun PantallaProducto(estado: EstadoUi, vm: InventarioViewModel) {
    val producto = estado.productoSeleccionado ?: return
    var tipo by remember { mutableStateOf(TipoMovimiento.ENTRADA) }
    var cantidad by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            TextButton(onClick = { vm.seleccionar(null) }, contentPadding = PaddingValues(0.dp)) { Text("← Volver") }
            Text(producto.nombre, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Colores.Texto)
            Text("Código ${producto.codigo}", color = Colores.TextoSuave)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi("Stock actual", "${producto.stock ?: 0}", Colores.PuntoAzul, Modifier.weight(1f))
                Kpi("Mínimo", "${producto.stockMinimo ?: "-"}", Colores.PuntoAmbar, Modifier.weight(1f))
            }
        }
        item {
            Tarjeta(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Registrar movimiento", fontWeight = FontWeight.Bold, color = Colores.Texto)
                    Spacer(Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        TipoMovimiento.entries.forEachIndexed { i, t ->
                            SegmentedButton(
                                selected = tipo == t, onClick = { tipo = t },
                                shape = SegmentedButtonDefaults.itemShape(i, TipoMovimiento.entries.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = Colores.AcentoSuave, activeContentColor = Colores.Acento),
                            ) { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 12.sp) }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Campo(if (tipo == TipoMovimiento.AJUSTE) "Nuevo stock total" else "Cantidad", cantidad,
                        { cantidad = it.filter(Char::isDigit) }, teclado = KeyboardType.Number)
                    Campo("Motivo", motivo, { motivo = it }, marcador = "Compra, merma, devolución…")
                    Spacer(Modifier.height(8.dp))
                    BotonPrimario("Guardar", enabled = !estado.cargando && cantidad.isNotBlank()) {
                        vm.registrarMovimiento(tipo, cantidad, motivo)
                        cantidad = ""
                        motivo = ""
                    }
                }
            }
        }
        item { Text("Kardex", fontWeight = FontWeight.Bold, color = Colores.Texto, modifier = Modifier.padding(top = 6.dp)) }
        if (estado.kardex.isEmpty()) item { Vacio("Sin movimientos registrados") }
        items(estado.kardex, key = { it.id }) { FilaMovimiento(it) }
    }
}

@Composable
private fun FilaMovimiento(m: Movimiento) {
    Tarjeta(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                when (m.tipo) {
                    TipoMovimiento.ENTRADA -> Pill("Entrada", Colores.VerdeSuave, Colores.Verde)
                    TipoMovimiento.SALIDA -> Pill("Salida", Colores.RojoSuave, Colores.Rojo)
                    TipoMovimiento.AJUSTE -> Pill("Ajuste", Colores.AcentoSuave, Colores.Acento)
                }
                Spacer(Modifier.height(4.dp))
                Text(listOfNotNull(m.fecha?.take(16)?.replace('T', ' '), m.usuario, m.motivo?.takeIf { it.isNotBlank() })
                    .joinToString(" · "), color = Colores.TextoSuave, fontSize = 12.sp)
            }
            Text("${m.stockAnterior} → ${m.stockResultante}", fontWeight = FontWeight.SemiBold, color = Colores.Texto)
        }
    }
}

// ---------------- Piezas reutilizables ----------------

@Composable
private fun BarraInferior(seleccion: Int, alertas: Int, alCambiar: (Int) -> Unit) {
    NavigationBar(containerColor = Colores.Superficie, tonalElevation = 0.dp) {
        NavigationBarItem(selected = seleccion == 0, onClick = { alCambiar(0) },
            icon = { Text("▦", fontSize = 18.sp) }, label = { Text("Inventario") },
            colors = coloresNavegacion())
        NavigationBarItem(selected = seleccion == 1, onClick = { alCambiar(1) },
            icon = {
                BadgedBox(badge = { if (alertas > 0) Badge { Text("$alertas") } }) { Text("△", fontSize = 18.sp) }
            },
            label = { Text("Alertas") }, colors = coloresNavegacion())
    }
}

@Composable
private fun coloresNavegacion() = NavigationBarItemDefaults.colors(
    selectedIconColor = Colores.Acento, selectedTextColor = Colores.Acento,
    indicatorColor = Colores.AcentoSuave, unselectedIconColor = Colores.TextoSuave,
    unselectedTextColor = Colores.TextoSuave,
)

@Composable
private fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Colores.Superficie,
        border = BorderStroke(1.dp, Colores.Borde),
    ) { contenido() }
}

@Composable
private fun Marca(tamano: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(tamano).clip(RoundedCornerShape(12.dp)).background(Colores.Acento),
        contentAlignment = Alignment.Center,
    ) { Text("A", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
}

@Composable
private fun Campo(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit,
    marcador: String = "",
    esClave: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text,
) {
    Column(Modifier.padding(vertical = 5.dp)) {
        Text(etiqueta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF374151))
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = valor, onValueChange = alCambiar, singleLine = true,
            placeholder = { if (marcador.isNotEmpty()) Text(marcador) },
            visualTransformation = if (esClave) PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            shape = RoundedCornerShape(12.dp), colors = coloresCampo(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun coloresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Colores.Acento, unfocusedBorderColor = Colores.Borde,
    focusedContainerColor = Colores.Superficie, unfocusedContainerColor = Colores.Superficie,
)

@Composable
private fun BotonPrimario(texto: String, enabled: Boolean = true, alPulsar: () -> Unit) {
    Button(
        onClick = alPulsar, enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Colores.Acento),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) { Text(texto, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Vacio(texto: String) {
    Text(texto, color = Color(0xFF9CA3AF), modifier = Modifier.fillMaxWidth().padding(24.dp))
}
