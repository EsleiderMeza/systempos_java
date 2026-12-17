package com.almastock.movil.datos

import kotlinx.serialization.Serializable

@Serializable
enum class TipoMovimiento { ENTRADA, SALIDA, AJUSTE }

@Serializable
data class Proveedor(
    val id: Long? = null,
    val nombre: String = "",
    val documento: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val email: String? = null,
)

@Serializable
data class Producto(
    val id: Long,
    val codigo: String = "",
    val nombre: String = "",
    val descripcion: String? = null,
    val precioCompra: Double? = null,
    val precioVenta: Double? = null,
    val stock: Int? = 0,
    val stockMinimo: Int? = null,
    val activo: Int? = 1,
    val proveedor: Proveedor? = null,
) {
    val estaActivo: Boolean get() = activo != 0

    val estado: EstadoStock
        get() {
            val actual = stock ?: 0
            return when {
                !estaActivo -> EstadoStock.INACTIVO
                actual == 0 -> EstadoStock.AGOTADO
                stockMinimo != null && actual <= stockMinimo -> EstadoStock.STOCK_BAJO
                else -> EstadoStock.OK
            }
        }
}

enum class EstadoStock(val texto: String) {
    OK("OK"), STOCK_BAJO("Stock bajo"), AGOTADO("Agotado"), INACTIVO("Inactivo")
}

/** Motivo de un movimiento (Compra, Venta, Daño, Vencimiento…). */
@Serializable
data class Motivo(val codigo: String, val etiqueta: String, val tipo: TipoMovimiento)

@Serializable
data class Movimiento(
    val id: Long,
    val producto: Producto? = null,
    val tipo: TipoMovimiento,
    val cantidad: Int,
    val stockAnterior: Int,
    val stockResultante: Int,
    val categoria: String? = null,
    val motivoEtiqueta: String? = null,
    val motivo: String? = null,
    val referencia: String? = null,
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
    /** Código del motivo (COMPRA, VENTA, DANO…). */
    val categoria: String? = null,
    /** Detalle libre opcional. */
    val motivo: String? = null,
    val referencia: String? = null,
)

/** Datos para crear o editar un producto. El stock no se envía: solo cambia con movimientos. */
@Serializable
data class DatosProducto(
    val codigo: String,
    val nombre: String,
    val descripcion: String? = null,
    val precioCompra: Double,
    val precioVenta: Double,
    val stockMinimo: Int,
    val proveedorId: Long? = null,
    val stockInicial: Int? = null,
)

@Serializable
data class LineaMotivo(val tipo: String, val motivo: String, val unidades: Long, val movimientos: Long)

@Serializable
data class LineaProducto(val codigo: String, val nombre: String, val entradas: Long, val salidas: Long)

@Serializable
data class LineaProveedor(val proveedor: String, val productos: Long, val valor: Double)

@Serializable
data class ReporteInventario(
    val desde: String = "",
    val hasta: String = "",
    val totalMovimientos: Long = 0,
    val unidadesEntrada: Long = 0,
    val unidadesSalida: Long = 0,
    val ajustes: Long = 0,
    val porMotivo: List<LineaMotivo> = emptyList(),
    val productosMasMovidos: List<LineaProducto> = emptyList(),
    val valorPorProveedor: List<LineaProveedor> = emptyList(),
)

@Serializable
internal data class RespuestaError(val mensaje: String? = null)
