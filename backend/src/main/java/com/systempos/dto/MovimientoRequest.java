package com.systempos.dto;

import com.systempos.model.TipoMovimiento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Petición para registrar una entrada, salida o ajuste de inventario.
 * En un AJUSTE, la cantidad es el nuevo stock absoluto.
 */
public record MovimientoRequest(
        @NotNull Long productoId,
        @NotNull TipoMovimiento tipo,
        @NotNull @Min(0) Integer cantidad,
        @Size(max = 255) String motivo
) {
}
