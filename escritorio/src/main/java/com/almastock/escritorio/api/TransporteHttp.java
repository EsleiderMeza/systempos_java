package com.almastock.escritorio.api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Implementación real con java.net.http.HttpClient.
 */
public class TransporteHttp implements Transporte {

    private static final Duration TIEMPO_ESPERA = Duration.ofSeconds(10);
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIEMPO_ESPERA).build();

    @Override
    public Respuesta enviar(String metodo, String url, String cuerpoJson, String autorizacion)
            throws IOException, InterruptedException {
        HttpRequest.BodyPublisher cuerpo = cuerpoJson == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(cuerpoJson);
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(url))
                .timeout(TIEMPO_ESPERA)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .method(metodo, cuerpo);
        if (autorizacion != null) {
            peticion.header("Authorization", autorizacion);
        }
        HttpResponse<String> respuesta = http.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
        return new Respuesta(respuesta.statusCode(), respuesta.body());
    }
}
