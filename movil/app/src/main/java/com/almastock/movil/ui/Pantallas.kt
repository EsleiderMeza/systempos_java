package com.almastock.movil.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.almastock.movil.datos.TipoMovimiento

/** Dirección del PC visto desde el emulador de Android. En un celular real use la IP del PC. */
private const val SERVIDOR_POR_DEFECTO = "http://10.0.2.2:8081"

@Composable
fun AppAlmaStock(vm: InventarioViewModel = viewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val contexto = LocalContext.current

    LaunchedEffect(estado.error, estado.mensaje) {
        val texto = estado.error ?: estado.mensaje
        if (texto != null) {
            avisos.showSnackbar(texto)
            vm.limpiarAvisos()
        }
    }
    LaunchedEffect(estado.csvParaCompartir) {
        estado.csvParaCompartir?.let { csv ->
            val envio = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "Movimientos AlmaStock")
                putExtra(Intent.EXTRA_TEXT, csv)
            }
            contexto.startActivity(Intent.createChooser(envio, "Compartir reporte CSV"))
            vm.csvCompartido()
        }
    }

    val conSesion = estado.usuario != null
    val enLista = conSesion && estado.productoSeleccionado == null && estado.formulario == null
    Scaffold(
        containerColor = Colores.Fondo,
        snackbarHost = { SnackbarHost(avisos) },
        bottomBar = { if (enLista) BarraInferior(estado.seccion, estado.alertas.size, vm::irA) },
    ) { relleno ->
        Box(Modifier.padding(relleno).fillMaxSize()) {
            val formulario = estado.formulario
            when {
                !conSesion -> PantallaLogin(estado.cargando, vm::iniciarSesion)
                formulario is Formulario.ProductoForm -> {
                    BackHandler { vm.abrirFormulario(null) }
                    PantallaProductoForm(formulario.producto, estado, vm)
                }
                formulario is Formulario.ProveedorForm -> {
                    BackHandler { vm.abrirFormulario(null) }
                    PantallaProveedorForm(formulario.proveedor, estado, vm)
                }
                estado.productoSeleccionado != null -> {
                    BackHandler { vm.seleccionar(null) }
                    PantallaProducto(estado, vm)
                }
                else -> {
                    if (estado.seccion in listOf(Seccion.PROVEEDORES, Seccion.REPORTES)) {
                        BackHandler { vm.irA(Seccion.MAS) }
                    }
                    when (estado.seccion) {
                        Seccion.INICIO -> PantallaInicio(estado, vm)
                        Seccion.INVENTARIO -> PantallaInventario(estado, vm)
                        Seccion.MOVIMIENTOS -> PantallaMovimientos(estado, vm)
                        Seccion.ALERTAS -> PantallaAlertas(estado, vm)
                        Seccion.MAS -> PantallaMas(estado, vm)
                        Seccion.PROVEEDORES -> PantallaProveedores(estado, vm)
                        Seccion.REPORTES -> PantallaReportes(estado, vm)
                    }
                }
            }
            if (estado.cargando) {
                LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter), color = Colores.Acento)
            }
        }
    }
}

/** Lista con el mismo margen y separación en todas las pantallas. */
@Composable
internal fun Lista(contenido: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = contenido,
    )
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
                Text("Ingresa a AlmaStock, el inventario de tu bodega", color = Colores.TextoSuave)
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

// ---------------- Inicio ----------------

@Composable
private fun PantallaInicio(estado: EstadoUi, vm: InventarioViewModel) = Lista {
    item {
        Encabezado("Hola, ${estado.usuario}", "Así está tu inventario hoy") {
            TextButton(onClick = vm::recargar) { Text("Actualizar") }
            TextButton(onClick = vm::cerrarSesion) { Text("Salir", color = Colores.TextoSuave) }
        }
    }
    estado.resumen?.let { item { Indicadores(it) } }
    item { TituloSeccion("Necesitan reposición") }
    if (estado.alertas.isEmpty()) item { Vacio("Todo en orden") }
    items(estado.alertas.take(5), key = { "a${it.id}" }) { FilaProducto(it) { vm.seleccionar(it) } }
    item { TituloSeccion("Últimos movimientos") }
    if (estado.movimientos.isEmpty()) item { Vacio("Aún no hay movimientos") }
    items(estado.movimientos.take(6), key = { "m${it.id}" }) { m ->
        FilaMovimiento(m, mostrarProducto = true) { m.producto?.let(vm::seleccionar) }
    }
}

// ---------------- Inventario ----------------

@Composable
private fun PantallaInventario(estado: EstadoUi, vm: InventarioViewModel) {
    var busqueda by remember { mutableStateOf("") }
    val filtrados = remember(estado.productos, busqueda) {
        val t = busqueda.trim().lowercase()
        estado.productos.filter {
            t.isEmpty() || "${it.nombre} ${it.codigo} ${it.proveedor?.nombre.orEmpty()}".lowercase().contains(t)
        }
    }
    Lista {
        item {
            Encabezado("Inventario", "Catálogo y existencias en bodega") {
                TextButton(onClick = vm::recargar) { Text("Actualizar") }
            }
        }
        estado.resumen?.let { item { Indicadores(it) } }
        item {
            OutlinedTextField(
                value = busqueda, onValueChange = { busqueda = it },
                placeholder = { Text("Buscar por nombre, código o proveedor…") },
                singleLine = true, shape = RoundedCornerShape(12.dp),
                colors = coloresCampo(), modifier = Modifier.fillMaxWidth(),
            )
        }
        item { BotonPrimario("+ Nuevo producto") { vm.abrirFormulario(Formulario.ProductoForm(null)) } }
        if (filtrados.isEmpty()) item { Vacio("No hay productos para mostrar") }
        items(filtrados, key = { it.id }) { FilaProducto(it) { vm.seleccionar(it) } }
        item {
            Text("El stock solo cambia con movimientos. Toca un producto para registrar uno o ver su kardex.",
                color = Colores.TextoSuave, fontSize = 12.sp)
        }
    }
}

// ---------------- Movimientos ----------------

@Composable
private fun PantallaMovimientos(estado: EstadoUi, vm: InventarioViewModel) = Lista {
    item { Encabezado("Movimientos", "Todo lo que entra y sale de la bodega, con su motivo") }
    item {
        Tarjeta(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Registrar movimiento", fontWeight = FontWeight.Bold, color = Colores.Texto)
                Text("Elige el producto en Inventario o en esta lista; ahí indicas el tipo, el motivo y la referencia.",
                    color = Colores.TextoSuave, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                BotonPrimario("Elegir producto") { vm.irA(Seccion.INVENTARIO) }
            }
        }
    }
    item { TituloSeccion("Últimos movimientos") }
    if (estado.movimientos.isEmpty()) item { Vacio("Aún no hay movimientos registrados") }
    items(estado.movimientos, key = { it.id }) { m ->
        FilaMovimiento(m, mostrarProducto = true) { m.producto?.let(vm::seleccionar) }
    }
}

// ---------------- Alertas ----------------

@Composable
private fun PantallaAlertas(estado: EstadoUi, vm: InventarioViewModel) = Lista {
    item { Encabezado("Alertas", "Productos activos que necesitan reposición") }
    item {
        Segmentado(listOf(false, true), estado.soloAgotados,
            { if (it) "Solo agotados" else "Stock bajo o agotado" }, vm::filtrarAlertas)
    }
    if (estado.alertas.isEmpty()) item { Vacio("Todo en orden: ningún producto en esta lista") }
    items(estado.alertas, key = { it.id }) { p ->
        FilaProducto(p) { vm.seleccionar(p) }
    }
}

// ---------------- Más ----------------

@Composable
private fun PantallaMas(estado: EstadoUi, vm: InventarioViewModel) = Lista {
    item { Encabezado("Más", "Proveedores y reportes") }
    item {
        OpcionMenu("◫", "Proveedores", "${estado.proveedores.size} registrados") { vm.irA(Seccion.PROVEEDORES) }
    }
    item {
        OpcionMenu("▤", "Reportes", "Salidas por motivo, más movidos y valor por proveedor") { vm.irA(Seccion.REPORTES) }
    }
    item {
        Text("Los usuarios se administran desde el sitio web (solo administradores).",
            color = Colores.TextoSuave, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
    item { BotonSecundario("Cerrar sesión", modifier = Modifier.fillMaxWidth(), alPulsar = vm::cerrarSesion) }
}

@Composable
private fun OpcionMenu(icono: String, titulo: String, detalle: String, alTocar: () -> Unit) {
    Tarjeta(Modifier.fillMaxWidth().clickable(onClick = alTocar)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(10.dp), color = Colores.AcentoSuave, modifier = Modifier.size(38.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(icono, color = Colores.Acento, fontSize = 18.sp) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.SemiBold, color = Colores.Texto)
                Text(detalle, color = Colores.TextoSuave, fontSize = 12.sp)
            }
            Text("›", color = Colores.TextoSuave, fontSize = 22.sp)
        }
    }
}

// ---------------- Barra inferior ----------------

@Composable
private fun BarraInferior(seccion: Seccion, alertas: Int, alCambiar: (Seccion) -> Unit) {
    val actual = if (seccion == Seccion.PROVEEDORES || seccion == Seccion.REPORTES) Seccion.MAS else seccion
    NavigationBar(containerColor = Colores.Superficie, tonalElevation = 0.dp) {
        listOf(
            Triple(Seccion.INICIO, "⌂", "Inicio"),
            Triple(Seccion.INVENTARIO, "▦", "Inventario"),
            Triple(Seccion.MOVIMIENTOS, "⇄", "Movim."),
            Triple(Seccion.ALERTAS, "△", "Alertas"),
            Triple(Seccion.MAS, "☰", "Más"),
        ).forEach { (destino, icono, texto) ->
            NavigationBarItem(
                selected = actual == destino, onClick = { alCambiar(destino) },
                icon = {
                    if (destino == Seccion.ALERTAS) {
                        BadgedBox(badge = { if (alertas > 0) Badge { Text("$alertas") } }) { Text(icono, fontSize = 18.sp) }
                    } else {
                        Text(icono, fontSize = 18.sp)
                    }
                },
                label = { Text(texto, maxLines = 1, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Colores.Acento, selectedTextColor = Colores.Acento,
                    indicatorColor = Colores.AcentoSuave, unselectedIconColor = Colores.TextoSuave,
                    unselectedTextColor = Colores.TextoSuave,
                ),
            )
        }
    }
}

/** Texto legible del tipo de movimiento. */
internal fun TipoMovimiento.texto() = name.lowercase().replaceFirstChar { it.uppercase() }
