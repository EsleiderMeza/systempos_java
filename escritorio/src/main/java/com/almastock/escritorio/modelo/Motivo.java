package com.almastock.escritorio.modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Motivo de un movimiento (Compra, Venta, Daño, Vencimiento…), tal como lo publica la API.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Motivo(String codigo, String etiqueta, TipoMovimiento tipo) {
    @Override
    public String toString() {
        return etiqueta;
    }
}
