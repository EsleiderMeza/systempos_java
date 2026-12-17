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
        String categoria,
        String motivoEtiqueta,
        String motivo,
        String referencia,
        String usuario,
        LocalDateTime fecha
) {
    public String getNombreProducto() {
        return producto == null ? "" : producto.getNombre();
    }

    /** Motivo legible; si hay detalle libre se agrega entre paréntesis. */
    public String getMotivoCompleto() {
        String base = motivoEtiqueta == null ? "—" : motivoEtiqueta;
        return motivo == null || motivo.isBlank() ? base : base + " (" + motivo + ")";
    }
}
