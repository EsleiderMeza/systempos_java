package com.systempos.dto;

import java.time.LocalDateTime;

/**
 * Formato uniforme de error que devuelve la API.
 */
public record ErrorResponse(int status, String error, String mensaje, LocalDateTime fecha) {
    public static ErrorResponse of(int status, String error, String mensaje) {
        return new ErrorResponse(status, error, mensaje, LocalDateTime.now());
    }
}
