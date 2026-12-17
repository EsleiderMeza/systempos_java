package com.systempos.dto;

import com.systempos.model.MotivoMovimiento;
import com.systempos.model.TipoMovimiento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Petición para registrar una entrada, salida o ajuste de inventario.
 * En un AJUSTE, la cantidad es el nuevo stock absoluto.
 * La categoría es opcional: si no se envía se usa el motivo por defecto del tipo.
 */
public record MovimientoRequest(
        @NotNull Long productoId,
        @NotNull TipoMovimiento tipo,
        @NotNull @Min(0) Integer cantidad,
        MotivoMovimiento categoria,
        @Size(max = 255) String motivo,
        @Size(max = 60) String referencia
) {
    /** Atajo para movimientos internos sin categoría ni referencia. */
    public static MovimientoRequest simple(Long productoId, TipoMovimiento tipo, Integer cantidad, String motivo) {
        return new MovimientoRequest(productoId, tipo, cantidad, null, motivo, null);
    }
}
