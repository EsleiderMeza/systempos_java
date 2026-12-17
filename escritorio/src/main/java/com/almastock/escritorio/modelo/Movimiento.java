package com.almastock.escritorio.modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/**
 * Registro del kardex devuelto por la API.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Movimiento(
        Long id,
        Producto producto,
        TipoMovimiento tipo,
        Integer cantidad,
        Integer stockAnterior,
        Integer stockResultante,
        String motivo,
        String usuario,
        LocalDateTime fecha
) {
    public String getNombreProducto() {
        return producto == null ? "" : producto.getNombre();
    }
}
