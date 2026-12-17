package com.almastock.movil.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.almastock.movil.datos.ApiCliente
import com.almastock.movil.datos.ApiException
import com.almastock.movil.datos.Movimiento
import com.almastock.movil.datos.Producto
import com.almastock.movil.datos.ResumenInventario
import com.almastock.movil.datos.SolicitudMovimiento
import com.almastock.movil.datos.TipoMovimiento
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado completo de la pantalla; la interfaz solo lo dibuja. */
data class EstadoUi(
    val usuario: String? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null,
    val resumen: ResumenInventario? = null,
    val productos: List<Producto> = emptyList(),
    val alertas: List<Producto> = emptyList(),
    val productoSeleccionado: Producto? = null,
    val kardex: List<Movimiento> = emptyList(),
)

class InventarioViewModel(
    private val crearCliente: (String) -> ApiCliente = { ApiCliente(it) },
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
            _estado.update { it.copy(usuario = usuario.trim()) }
            recargar()
        }
    }

    fun cerrarSesion() {
        api = null
        _estado.value = EstadoUi()
    }

    fun buscar(texto: String) = ejecutar {
        val lista = requireApi().listarProductos(texto)
        _estado.update { it.copy(productos = lista) }
    }

    fun recargar() = ejecutar {
        val cliente = requireApi()
        val resumen = cliente.obtenerResumen()
        val productos = cliente.listarProductos()
        val alertas = cliente.listarStockBajo()
        _estado.update { it.copy(resumen = resumen, productos = productos, alertas = alertas) }
    }

    fun seleccionar(producto: Producto?) {
        _estado.update { it.copy(productoSeleccionado = producto, kardex = emptyList()) }
        if (producto != null) ejecutar {
            val kardex = requireApi().obtenerKardex(producto.id)
            _estado.update { it.copy(kardex = kardex) }
        }
    }

    fun registrarMovimiento(tipo: TipoMovimiento, cantidadTexto: String, motivo: String) {
        val producto = _estado.value.productoSeleccionado ?: return
        val cantidad = cantidadTexto.trim().toIntOrNull()
        if (cantidad == null || cantidad < 0) {
            _estado.update { it.copy(error = "La cantidad debe ser un número entero positivo") }
            return
        }
        ejecutar {
            val cliente = requireApi()
            val actualizado = cliente.registrarMovimiento(
                SolicitudMovimiento(producto.id, tipo, cantidad, motivo.trim()))
            val kardex = cliente.obtenerKardex(actualizado.id)
            _estado.update {
                it.copy(
                    productoSeleccionado = actualizado,
                    kardex = kardex,
                    mensaje = "Movimiento registrado. Stock actual: ${actualizado.stock}",
                )
            }
            recargar()
        }
    }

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
