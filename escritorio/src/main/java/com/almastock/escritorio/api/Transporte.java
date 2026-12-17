package com.almastock.escritorio.api;

import java.io.IOException;

/**
 * Abstracción del envío HTTP; permite probar el cliente sin servidor real.
 */
public interface Transporte {

    record Respuesta(int status, String cuerpo) {
        public boolean exitosa() {
            return status >= 200 && status < 300;
        }
    }

    Respuesta enviar(String metodo, String url, String cuerpoJson, String autorizacion)
            throws IOException, InterruptedException;
}
