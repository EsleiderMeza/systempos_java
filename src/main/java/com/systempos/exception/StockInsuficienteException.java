package com.systempos.exception;

/**
 * Se lanza cuando una salida dejaría el stock en negativo.
 */
public class StockInsuficienteException extends RuntimeException {
    public StockInsuficienteException(String producto, int disponible, int solicitado) {
        super("Stock insuficiente para " + producto + ": disponible " + disponible + ", solicitado " + solicitado);
    }
}
