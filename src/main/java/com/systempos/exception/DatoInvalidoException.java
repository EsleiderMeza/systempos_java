package com.systempos.exception;

/**
 * Se lanza cuando una petición trae datos que violan una regla de negocio.
 */
public class DatoInvalidoException extends RuntimeException {
    public DatoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
