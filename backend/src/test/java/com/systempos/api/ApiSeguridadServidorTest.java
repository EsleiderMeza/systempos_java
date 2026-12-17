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

    @Test
    void apiSinCredencialesResponde401() {
        ResponseEntity<String> respuesta = rest.getForEntity("/api/v1/inventario/resumen", String.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void apiConCredencialesInvalidasResponde401() {
        ResponseEntity<String> respuesta = rest.withBasicAuth("nadie", "mala")
                .getForEntity("/api/v1/productos", String.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
