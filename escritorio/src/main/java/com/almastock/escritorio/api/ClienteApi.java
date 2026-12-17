package com.almastock.escritorio.api;

import com.almastock.escritorio.modelo.Movimiento;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.ResumenInventario;
import com.almastock.escritorio.modelo.TipoMovimiento;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Cliente de la API REST de AlmaStock (/api/v1).
 */
public class ClienteApi {

    private final String urlBase;
    private final Transporte transporte;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private String autorizacion;

    public ClienteApi(String urlBase, Transporte transporte) {
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.transporte = transporte;
    }

    /** Valida las credenciales contra el servidor y las guarda para las siguientes peticiones. */
    public void iniciarSesion(String usuario, String clave) throws ApiException {
        String credenciales = Base64.getEncoder()
                .encodeToString((usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
        this.autorizacion = "Basic " + credenciales;
        try {
            obtenerResumen();
        } catch (ApiException e) {
            this.autorizacion = null;
            throw e.getStatus() == 401 ? new ApiException(401, "Usuario o contraseña incorrectos") : e;
        }
    }

    public List<Producto> listarProductos(String buscar) throws ApiException {
        String ruta = "/api/v1/productos";
        if (buscar != null && !buscar.isBlank()) {
            ruta += "?buscar=" + URLEncoder.encode(buscar.trim(), StandardCharsets.UTF_8);
        }
        return leer(enviar("GET", ruta, null), new TypeReference<>() { });
    }

    public ResumenInventario obtenerResumen() throws ApiException {
        return leer(enviar("GET", "/api/v1/inventario/resumen", null), new TypeReference<>() { });
    }

    public List<Producto> listarStockBajo() throws ApiException {
        return leer(enviar("GET", "/api/v1/inventario/stock-bajo", null), new TypeReference<>() { });
    }

    public List<Movimiento> listarMovimientos() throws ApiException {
        return leer(enviar("GET", "/api/v1/inventario/movimientos", null), new TypeReference<>() { });
    }

    public List<Movimiento> obtenerKardex(long productoId) throws ApiException {
        return leer(enviar("GET", "/api/v1/inventario/movimientos/producto/" + productoId, null),
                new TypeReference<>() { });
    }

    public Producto registrarMovimiento(long productoId, TipoMovimiento tipo, int cantidad, String motivo)
            throws ApiException {
        Map<String, Object> cuerpo = Map.of(
                "productoId", productoId,
                "tipo", tipo.name(),
                "cantidad", cantidad,
                "motivo", motivo == null ? "" : motivo);
        return leer(enviar("POST", "/api/v1/inventario/movimientos", escribir(cuerpo)), new TypeReference<>() { });
    }

    public Producto crearProducto(Producto producto) throws ApiException {
        return leer(enviar("POST", "/api/v1/productos", escribir(producto)), new TypeReference<>() { });
    }

    private String enviar(String metodo, String ruta, String cuerpo) throws ApiException {
        Transporte.Respuesta respuesta;
        try {
            respuesta = transporte.enviar(metodo, urlBase + ruta, cuerpo, autorizacion);
        } catch (IOException e) {
            throw new ApiException(0, "No se pudo conectar con el servidor " + urlBase);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "La petición fue interrumpida");
        }
        if (!respuesta.exitosa()) {
            throw new ApiException(respuesta.status(), extraerMensajeError(respuesta));
        }
        return respuesta.cuerpo();
    }

    private String extraerMensajeError(Transporte.Respuesta respuesta) {
        if (respuesta.status() == 401) return "Sesión no válida, vuelva a iniciar sesión";
        if (respuesta.status() == 403) return "No tiene permisos para esta acción";
        try {
            JsonNode nodo = json.readTree(respuesta.cuerpo());
            if (nodo != null && nodo.hasNonNull("mensaje")) {
                return nodo.get("mensaje").asText();
            }
        } catch (JsonProcessingException | IllegalArgumentException ignorado) {
            // el cuerpo no es JSON: se usa el mensaje genérico
        }
        return "Error del servidor (" + respuesta.status() + ")";
    }

    private <T> T leer(String cuerpo, TypeReference<T> tipo) throws ApiException {
        try {
            return json.readValue(cuerpo, tipo);
        } catch (JsonProcessingException e) {
            throw new ApiException(0, "Respuesta inesperada del servidor");
        }
    }

    private String escribir(Object valor) throws ApiException {
        try {
            return json.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new ApiException(0, "No se pudo preparar la petición");
        }
    }
}
