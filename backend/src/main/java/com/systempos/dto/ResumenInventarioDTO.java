package com.systempos.dto;

import java.math.BigDecimal;

/**
 * Indicadores generales del inventario.
 */
public record ResumenInventarioDTO(
        long totalProductos,
        long productosStockBajo,
        long productosSinStock,
        BigDecimal valorCosto,
        BigDecimal valorVenta
) {
}
