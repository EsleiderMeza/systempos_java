package com.systempos.dto;

import com.systempos.model.Producto;

import java.math.BigDecimal;

/**
 * Datos para crear o editar un producto desde la API.
 * El stock no se envía: un producto nuevo arranca con {@code stockInicial} como entrada por compra
 * y después solo cambia con movimientos.
 */
public record ProductoRequest(
        String codigo,
        String nombre,
        String descripcion,
        BigDecimal precioCompra,
        BigDecimal precioVenta,
        Integer stockMinimo,
        Long proveedorId,
        Integer stockInicial
) {
    public Producto aProducto(Long id) {
        Producto p = new Producto();
        p.setId(id);
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setDescripcion(descripcion);
        p.setPrecioCompra(precioCompra);
        p.setPrecioVenta(precioVenta);
        p.setStockMinimo(stockMinimo);
        return p;
    }
}
