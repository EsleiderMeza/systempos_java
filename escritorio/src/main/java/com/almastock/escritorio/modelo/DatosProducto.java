package com.almastock.escritorio.modelo;

import java.math.BigDecimal;

/**
 * Datos que se envían para crear o editar un producto. El stock no va aquí:
 * un producto nuevo entra con {@code stockInicial} y después solo cambia con movimientos.
 */
public record DatosProducto(
        String codigo,
        String nombre,
        String descripcion,
        BigDecimal precioCompra,
        BigDecimal precioVenta,
        Integer stockMinimo,
        Long proveedorId,
        Integer stockInicial
) {
}
