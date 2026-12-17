package com.almastock.escritorio.modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Reporte de movimientos de un periodo.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReporteInventario(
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
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LineaMotivo(String tipo, String motivo, long unidades, long movimientos) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LineaProducto(String codigo, String nombre, long entradas, long salidas) { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LineaProveedor(String proveedor, long productos, BigDecimal valor) { }
}
