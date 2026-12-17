package com.almastock.escritorio.modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ResumenInventario(
        long totalProductos,
        long productosStockBajo,
        long productosSinStock,
        BigDecimal valorCosto,
        BigDecimal valorVenta
) {
}
