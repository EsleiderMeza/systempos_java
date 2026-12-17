package com.almastock.movil.datos

import kotlinx.serialization.Serializable

@Serializable
enum class TipoMovimiento { ENTRADA, SALIDA, AJUSTE }

@Serializable
data class Producto(
    val id: Long,
    val codigo: String = "",
    val nombre: String = "",
    val precioCompra: Double? = null,
    val precioVenta: Double? = null,
    val stock: Int? = 0,
    val stockMinimo: Int? = null,
) {
    val estado: EstadoStock
        get() {
            val actual = stock ?: 0
            return when {
                actual == 0 -> EstadoStock.AGOTADO
                stockMinimo != null && actual <= stockMinimo -> EstadoStock.STOCK_BAJO
                else -> EstadoStock.OK
            }
        }
}

enum class EstadoStock(val texto: String) { OK("OK"), STOCK_BAJO("Stock bajo"), AGOTADO("Agotado") }

@Serializable
data class Movimiento(
    val id: Long,
    val producto: Producto? = null,
    val tipo: TipoMovimiento,
    val cantidad: Int,
    val stockAnterior: Int,
    val stockResultante: Int,
    val motivo: String? = null,
    val usuario: String? = null,
    val fecha: String? = null,
)

@Serializable
data class ResumenInventario(
    val totalProductos: Long = 0,
    val productosStockBajo: Long = 0,
    val productosSinStock: Long = 0,
    val valorCosto: Double = 0.0,
    val valorVenta: Double = 0.0,
)

@Serializable
data class SolicitudMovimiento(
    val productoId: Long,
    val tipo: TipoMovimiento,
    val cantidad: Int,
    val motivo: String,
)

@Serializable
internal data class RespuestaError(val mensaje: String? = null)
