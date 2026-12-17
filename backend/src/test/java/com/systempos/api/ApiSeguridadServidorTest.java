package com.systempos.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba con servidor real (no MockMvc): verifica que la API responda 401 sin credenciales
 * en lugar de redirigir al login. Regresión de un defecto encontrado en la prueba manual.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiSeguridadServidorTest {

    @Autowired
    private TestRestTemplate rest;

    @org.springframework.boot.test.web.server.LocalServerPort
    private int puerto;

    @Test
    void apiSinCredencialesResponde401() {
        ResponseEntity<String> respuesta = rest.getForEntity("/api/v1/inventario/resumen", String.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginConClaveIncorrectaResponde401() throws Exception {
        java.net.http.HttpResponse<String> respuesta = postLogin("{\"usuario\":\"nadie\",\"clave\":\"mala\"}");
        assertThat(respuesta.statusCode()).isEqualTo(401);
        assertThat(respuesta.body()).contains("incorrectos");
    }

    @Test
    void loginSinDatosResponde400() throws Exception {
        assertThat(postLogin("{}").statusCode()).isEqualTo(400);
    }

    /** Cliente del JDK: RestTemplate no permite leer un 401 de un POST. */
    private java.net.http.HttpResponse<String> postLogin(String json) throws Exception {
        java.net.http.HttpRequest peticion = java.net.http.HttpRequest.newBuilder(
                        java.net.URI.create("http://localhost:" + puerto + "/api/login"))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                .build();
        return java.net.http.HttpClient.newHttpClient()
                .send(peticion, java.net.http.HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void apiConCredencialesInvalidasResponde401() {
        ResponseEntity<String> respuesta = rest.withBasicAuth("nadie", "mala")
                .getForEntity("/api/v1/productos", String.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
