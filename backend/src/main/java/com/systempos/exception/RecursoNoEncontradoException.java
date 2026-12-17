package com.systempos.exception;

/**
 * Se lanza cuando una entidad solicitada no existe.
 */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String recurso, Object id) {
        super(recurso + " no encontrado: " + id);
    }
}
