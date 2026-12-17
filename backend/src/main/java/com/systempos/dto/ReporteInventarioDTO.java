package com.systempos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Reporte de inventario para un rango de fechas.
 */
public record ReporteInventarioDTO(
        LocalDate desde,
        LocalDate hasta,
        long totalMovimientos,
        long unidadesEntrada,
        long unidadesSalida,
        long ajustes,
        List<LineaMotivo> porMotivo,
        List<LineaProducto> productosMasMovidos,
        List<LineaProveedor> valorPorProveedor
) {
    /** Unidades movidas por un motivo (por ejemplo, Venta: 40 unidades en 12 movimientos). */
    public record LineaMotivo(String tipo, String motivo, long unidades, long movimientos) {
    }

    public record LineaProducto(String codigo, String nombre, long entradas, long salidas) {
        public long total() {
            return entradas + salidas;
        }
    }

    public record LineaProveedor(String proveedor, long productos, BigDecimal valor) {
    }
}
