package com.almastock.movil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.almastock.movil.datos.EstadoStock
import com.almastock.movil.datos.Movimiento
import com.almastock.movil.datos.Producto
import com.almastock.movil.datos.ResumenInventario
import com.almastock.movil.datos.TipoMovimiento
import java.text.NumberFormat
import java.util.Locale

private val MONEDA: NumberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO"))

/** Dirección del PC visto desde el emulador de Android. En un celular real use la IP del PC. */
private const val SERVIDOR_POR_DEFECTO = "http://10.0.2.2:8081"

@Composable
fun AppAlmaStock(vm: InventarioViewModel = viewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }

    LaunchedEffect(estado.error, estado.mensaje) {
        val texto = estado.error ?: estado.mensaje
        if (texto != null) {
            avisos.showSnackbar(texto)
            vm.limpiarAvisos()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(avisos) }) { relleno ->
        Box(Modifier.padding(relleno).fillMaxSize()) {
            when {
                estado.usuario == null -> PantallaLogin(estado.cargando, vm::iniciarSesion)
                estado.productoSeleccionado != null -> {
                    BackHandler { vm.seleccionar(null) }
                    PantallaProducto(estado, vm)
                }
                else -> PantallaInventario(estado, vm)
            }
            if (estado.cargando) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun PantallaLogin(cargando: Boolean, alIngresar: (String, String, String) -> Unit) {
    var servidor by remember { mutableStateOf(SERVIDOR_POR_DEFECTO) }
    var usuario by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("AlmaStock", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Inventario para almacenes", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(servidor, { servidor = it }, label = { Text("Servidor") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(usuario, { usuario = it }, label = { Text("Usuario") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(clave, { clave = it }, label = { Text("Contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Button(onClick = { alIngresar(servidor, usuario, clave) }, enabled = !cargando,
            modifier = Modifier.fillMaxWidth()) { Text("Ingresar") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantallaInventario(estado: EstadoUi, vm: InventarioViewModel) {
    var pestana by remember { mutableIntStateOf(0) }
    var busqueda by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("AlmaStock") },
            actions = {
                TextButton(onClick = vm::recargar) { Text("Actualizar") }
                TextButton(onClick = vm::cerrarSesion) { Text("Salir") }
            },
        )
        estado.resumen?.let { Indicadores(it) }
        TabRow(selectedTabIndex = pestana) {
            Tab(pestana == 0, { pestana = 0 }, text = { Text("Inventario") })
            Tab(pestana == 1, { pestana = 1 }, text = { Text("Alertas (${estado.alertas.size})") })
        }
        if (pestana == 0) {
            OutlinedTextField(
                busqueda, { busqueda = it },
                label = { Text("Buscar por nombre o código") }, singleLine = true,
                trailingIcon = { TextButton(onClick = { vm.buscar(busqueda) }) { Text("Buscar") } },
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
        }
        val lista = if (pestana == 0) estado.productos else estado.alertas
        LazyColumn(Modifier.fillMaxSize()) {
            items(lista, key = { it.id }) { producto ->
                FilaProducto(producto) { vm.seleccionar(producto) }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun Indicadores(r: ResumenInventario) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Indicador("Productos", r.totalProductos.toString(), Modifier.weight(1f))
        Indicador("Stock bajo", r.productosStockBajo.toString(), Modifier.weight(1f))
        Indicador("Agotados", r.productosSinStock.toString(), Modifier.weight(1f))
    }
    Text("Valor del inventario: ${MONEDA.format(r.valorCosto)}",
        Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Indicador(titulo: String, valor: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(10.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium)
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FilaProducto(p: Producto, alTocar: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = alTocar).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(p.nombre, fontWeight = FontWeight.SemiBold)
            Text("${p.codigo} · mínimo ${p.stockMinimo ?: "-"}", style = MaterialTheme.typography.bodySmall)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("${p.stock ?: 0} und", fontWeight = FontWeight.Bold)
            EtiquetaEstado(p.estado)
        }
    }
}

@Composable
private fun EtiquetaEstado(estado: EstadoStock) {
    val color = when (estado) {
        EstadoStock.OK -> Color(0xFF2E7D32)
        EstadoStock.STOCK_BAJO -> Color(0xFFEF6C00)
        EstadoStock.AGOTADO -> Color(0xFFC62828)
    }
    Text(estado.texto, color = color, style = MaterialTheme.typography.labelSmall)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantallaProducto(estado: EstadoUi, vm: InventarioViewModel) {
    val producto = estado.productoSeleccionado ?: return
    var tipo by remember { mutableStateOf(TipoMovimiento.ENTRADA) }
    var cantidad by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(producto.nombre) },
            navigationIcon = { TextButton(onClick = { vm.seleccionar(null) }) { Text("Volver") } },
        )
        Column(Modifier.padding(12.dp)) {
            Text("Código ${producto.codigo}")
            Text("Stock actual: ${producto.stock ?: 0} (mínimo ${producto.stockMinimo ?: "-"})",
                fontWeight = FontWeight.Bold)
            producto.precioVenta?.let { Text("Precio de venta: ${MONEDA.format(it)}") }
            Spacer(Modifier.height(12.dp))
            Text("Registrar movimiento", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TipoMovimiento.entries.forEach { t ->
                    FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t.name) })
                }
            }
            OutlinedTextField(cantidad, { cantidad = it.filter(Char::isDigit) },
                label = { Text(if (tipo == TipoMovimiento.AJUSTE) "Nuevo stock total" else "Cantidad") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(motivo, { motivo = it }, label = { Text("Motivo") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                vm.registrarMovimiento(tipo, cantidad, motivo)
                cantidad = ""
                motivo = ""
            }, enabled = !estado.cargando && cantidad.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Guardar") }
            Spacer(Modifier.height(12.dp))
            Text("Kardex", style = MaterialTheme.typography.titleMedium)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            if (estado.kardex.isEmpty()) item {
                Text("Sin movimientos registrados", Modifier.padding(12.dp))
            }
            items(estado.kardex, key = { it.id }) { FilaMovimiento(it); HorizontalDivider() }
        }
    }
}

@Composable
private fun FilaMovimiento(m: Movimiento) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Column(Modifier.weight(1f)) {
            Text("${m.tipo} · ${m.cantidad}", fontWeight = FontWeight.SemiBold)
            Text(listOfNotNull(m.fecha?.take(16)?.replace('T', ' '), m.usuario, m.motivo?.takeIf { it.isNotBlank() })
                .joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
        Text("${m.stockAnterior} → ${m.stockResultante}")
    }
}
