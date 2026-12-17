package com.almastock.movil.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.almastock.movil.datos.ApiCliente
import com.almastock.movil.datos.ApiException
import com.almastock.movil.datos.DatosProducto
import com.almastock.movil.datos.Motivo
import com.almastock.movil.datos.Movimiento
import com.almastock.movil.datos.Producto
import com.almastock.movil.datos.Proveedor
import com.almastock.movil.datos.ReporteInventario
import com.almastock.movil.datos.ResumenInventario
import com.almastock.movil.datos.SolicitudMovimiento
import com.almastock.movil.datos.TipoMovimiento
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Secciones de la app: las mismas del sitio web (Usuarios solo se administra en la web). */
enum class Seccion { INICIO, INVENTARIO, MOVIMIENTOS, ALERTAS, MAS, PROVEEDORES, REPORTES }

/** Formularios que se abren encima de una sección. */
sealed interface Formulario {
    data class ProductoForm(val producto: Producto?) : Formulario
    data class ProveedorForm(val proveedor: Proveedor?) : Formulario
}

/** Estado completo de la pantalla; la interfaz solo lo dibuja. */
data class EstadoUi(
    val usuario: String? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null,
    val seccion: Seccion = Seccion.INICIO,
    val resumen: ResumenInventario? = null,
    val productos: List<Producto> = emptyList(),
    val alertas: List<Producto> = emptyList(),
    val soloAgotados: Boolean = false,
    val movimientos: List<Movimiento> = emptyList(),
    val motivos: List<Motivo> = emptyList(),
    val proveedores: List<Proveedor> = emptyList(),
    val diasReporte: Int = 30,
    val reporte: ReporteInventario? = null,
    val productoSeleccionado: Producto? = null,
    val kardex: List<Movimiento> = emptyList(),
    val formulario: Formulario? = null,
    /** CSV listo para compartir; la interfaz lo envía y luego lo limpia. */
    val csvParaCompartir: String? = null,
) {
    fun motivosDe(tipo: TipoMovimiento) = motivos.filter { it.tipo == tipo }
    fun productosDe(proveedorId: Long?) = productos.count { it.proveedor?.id == proveedorId }
}

class InventarioViewModel(
    private val crearCliente: (String) -> ApiCliente = { ApiCliente(it) },
    private val hoy: () -> Calendar = { Calendar.getInstance() },
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoUi())
    val estado: StateFlow<EstadoUi> = _estado.asStateFlow()
    private var api: ApiCliente? = null

    fun iniciarSesion(servidor: String, usuario: String, clave: String) {
        if (usuario.isBlank() || clave.isBlank()) {
            _estado.update { it.copy(error = "Escriba usuario y contraseña") }
            return
        }
        ejecutar {
            val cliente = crearCliente(servidor)
            cliente.iniciarSesion(usuario.trim(), clave)
            api = cliente
            val motivos = cliente.listarMotivos()
            _estado.update { it.copy(usuario = usuario.trim(), motivos = motivos) }
            cargarTodo()
        }
    }

    fun cerrarSesion() {
        api = null
        _estado.value = EstadoUi()
    }

    fun irA(seccion: Seccion) {
        _estado.update { it.copy(seccion = seccion, productoSeleccionado = null, formulario = null) }
        if (seccion == Seccion.REPORTES && _estado.value.reporte == null) cargarReporte()
    }

    fun recargar() = ejecutar { cargarTodo() }

    private suspend fun cargarTodo() {
        val cliente = requireApi()
        val resumen = cliente.obtenerResumen()
        val productos = cliente.listarProductos()
            .sortedWith(compareBy<Producto> { !it.estaActivo }.thenBy { it.nombre.lowercase() })
        val alertas = if (_estado.value.soloAgotados) cliente.listarSinStock() else cliente.listarStockBajo()
        val movimientos = cliente.listarMovimientos()
        val proveedores = cliente.listarProveedores()
        _estado.update {
            it.copy(resumen = resumen, productos = productos, alertas = alertas,
                movimientos = movimientos, proveedores = proveedores)
        }
    }

    fun filtrarAlertas(soloAgotados: Boolean) {
        _estado.update { it.copy(soloAgotados = soloAgotados) }
        ejecutar {
            val cliente = requireApi()
            val alertas = if (soloAgotados) cliente.listarSinStock() else cliente.listarStockBajo()
            _estado.update { it.copy(alertas = alertas) }
        }
    }

    // ---------- Producto y kardex ----------

    fun seleccionar(producto: Producto?) {
        _estado.update { it.copy(productoSeleccionado = producto, kardex = emptyList()) }
        if (producto != null) ejecutar {
            val kardex = requireApi().obtenerKardex(producto.id)
            _estado.update { it.copy(kardex = kardex) }
        }
    }

    fun registrarMovimiento(
        tipo: TipoMovimiento,
        cantidadTexto: String,
        motivo: Motivo?,
        referencia: String,
        detalle: String,
    ) {
        val producto = _estado.value.productoSeleccionado ?: return
        val cantidad = cantidadTexto.trim().toIntOrNull()
        if (cantidad == null || cantidad < 0) {
            _estado.update { it.copy(error = "La cantidad debe ser un número entero positivo") }
            return
        }
        ejecutar {
            val cliente = requireApi()
            val actualizado = cliente.registrarMovimiento(SolicitudMovimiento(
                productoId = producto.id, tipo = tipo, cantidad = cantidad, categoria = motivo?.codigo,
                motivo = detalle.trim().ifBlank { null }, referencia = referencia.trim().ifBlank { null }))
            val kardex = cliente.obtenerKardex(actualizado.id)
            _estado.update {
                it.copy(productoSeleccionado = actualizado, kardex = kardex,
                    mensaje = "Movimiento registrado. Stock actual: ${actualizado.stock}")
            }
            cargarTodo()
        }
    }

    fun abrirFormulario(formulario: Formulario?) = _estado.update { it.copy(formulario = formulario) }

    fun guardarProducto(id: Long?, datos: DatosProducto) {
        if (datos.codigo.isBlank() || datos.nombre.isBlank()) {
            _estado.update { it.copy(error = "Código y nombre son obligatorios") }
            return
        }
        ejecutar {
            val guardado = requireApi().guardarProducto(id, datos)
            _estado.update {
                it.copy(formulario = null, mensaje = "Producto guardado: ${guardado.nombre}",
                    productoSeleccionado = it.productoSeleccionado?.let { guardado })
            }
            cargarTodo()
        }
    }

    fun cambiarEstado(producto: Producto, activo: Boolean) = ejecutar {
        val actualizado = requireApi().cambiarEstadoProducto(producto.id, activo)
        _estado.update {
            it.copy(productoSeleccionado = actualizado,
                mensaje = if (activo) "Producto activado" else "Producto desactivado; su historial se conserva")
        }
        cargarTodo()
    }

    // ---------- Proveedores ----------

    fun guardarProveedor(proveedor: Proveedor) {
        if (listOf(proveedor.nombre, proveedor.documento, proveedor.telefono, proveedor.direccion).any { it.isBlank() }) {
            _estado.update { it.copy(error = "Empresa, NIT, teléfono y dirección son obligatorios") }
            return
        }
        ejecutar {
            requireApi().guardarProveedor(proveedor)
            _estado.update { it.copy(formulario = null, mensaje = "Proveedor guardado: ${proveedor.nombre}") }
            cargarTodo()
        }
    }

    fun eliminarProveedor(proveedor: Proveedor) = ejecutar {
        requireApi().eliminarProveedor(proveedor.id ?: return@ejecutar)
        _estado.update { it.copy(formulario = null, mensaje = "Proveedor eliminado") }
        cargarTodo()
    }

    // ---------- Reportes ----------

    fun cambiarPeriodo(dias: Int) {
        _estado.update { it.copy(diasReporte = dias) }
        cargarReporte()
    }

    private fun rango(): Pair<String, String> {
        // java.time no está disponible en Android 7 (minSdk 24), por eso se usa Calendar
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        val fin = hoy()
        val inicio = (fin.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -_estado.value.diasReporte) }
        return formato.format(inicio.time) to formato.format(fin.time)
    }

    fun cargarReporte() = ejecutar {
        val (desde, hasta) = rango()
        val reporte = requireApi().obtenerReporte(desde, hasta)
        _estado.update { it.copy(reporte = reporte) }
    }

    fun exportarCsv() = ejecutar {
        val (desde, hasta) = rango()
        val csv = requireApi().exportarReporteCsv(desde, hasta)
        _estado.update { it.copy(csvParaCompartir = csv) }
    }

    fun csvCompartido() = _estado.update { it.copy(csvParaCompartir = null) }

    fun avisarError(texto: String) = _estado.update { it.copy(error = texto) }

    fun limpiarAvisos() = _estado.update { it.copy(mensaje = null, error = null) }

    private fun requireApi(): ApiCliente =
        api ?: throw ApiException(401, "Sesión no iniciada")

    private fun ejecutar(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                bloque()
            } catch (e: ApiException) {
                _estado.update { it.copy(error = e.message) }
            } catch (e: kotlinx.serialization.SerializationException) {
                _estado.update { it.copy(error = "Respuesta inesperada del servidor") }
            } finally {
                _estado.update { it.copy(cargando = false) }
            }
        }
    }
}
