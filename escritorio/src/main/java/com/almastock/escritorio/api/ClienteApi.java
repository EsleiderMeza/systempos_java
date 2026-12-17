package com.almastock.escritorio.api;

import com.almastock.escritorio.modelo.DatosProducto;
import com.almastock.escritorio.modelo.Motivo;
import com.almastock.escritorio.modelo.Movimiento;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.Proveedor;
import com.almastock.escritorio.modelo.ReporteInventario;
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
import java.time.LocalDate;
import java.util.Base64;
import java.util.LinkedHashMap;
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

    /** Productos con los que se pueden registrar movimientos (los desactivados no aparecen). */
    public List<Producto> listarProductosActivos() throws ApiException {
        return listarProductos(null).stream().filter(Producto::estaActivo).toList();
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

    public List<Producto> listarSinStock() throws ApiException {
        return leer(enviar("GET", "/api/v1/inventario/sin-stock", null), new TypeReference<>() { });
    }

    public List<Motivo> listarMotivos() throws ApiException {
        return leer(enviar("GET", "/api/v1/inventario/motivos", null), new TypeReference<>() { });
    }

    /**
     * Registra una entrada, salida o ajuste. {@code motivo} es el código (COMPRA, VENTA, DANO…);
     * {@code detalle} y {@code referencia} son opcionales.
     */
    public Producto registrarMovimiento(long productoId, TipoMovimiento tipo, int cantidad, String motivo,
                                        String detalle, String referencia) throws ApiException {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("productoId", productoId);
        cuerpo.put("tipo", tipo.name());
        cuerpo.put("cantidad", cantidad);
        cuerpo.put("categoria", vacioANulo(motivo));
        cuerpo.put("motivo", vacioANulo(detalle));
        cuerpo.put("referencia", vacioANulo(referencia));
        return leer(enviar("POST", "/api/v1/inventario/movimientos", escribir(cuerpo)), new TypeReference<>() { });
    }

    /** Crea el producto si {@code id} es nulo; si no, actualiza sus datos (nunca el stock). */
    public Producto guardarProducto(Long id, DatosProducto datos) throws ApiException {
        String cuerpo = escribir(datos);
        String respuesta = id == null
                ? enviar("POST", "/api/v1/productos", cuerpo)
                : enviar("PUT", "/api/v1/productos/" + id, cuerpo);
        return leer(respuesta, new TypeReference<>() { });
    }

    public Producto cambiarEstadoProducto(long id, boolean activo) throws ApiException {
        return leer(enviar("PUT", "/api/v1/productos/" + id + "/estado?activo=" + activo, null),
                new TypeReference<>() { });
    }

    public List<Proveedor> listarProveedores() throws ApiException {
        return leer(enviar("GET", "/api/v1/proveedores", null), new TypeReference<>() { });
    }

    public Proveedor guardarProveedor(Proveedor proveedor) throws ApiException {
        String cuerpo = escribir(proveedor);
        String respuesta = proveedor.getId() == null
                ? enviar("POST", "/api/v1/proveedores", cuerpo)
                : enviar("PUT", "/api/v1/proveedores/" + proveedor.getId(), cuerpo);
        return leer(respuesta, new TypeReference<>() { });
    }

    public void eliminarProveedor(long id) throws ApiException {
        enviar("DELETE", "/api/v1/proveedores/" + id, null);
    }

    public ReporteInventario obtenerReporte(LocalDate desde, LocalDate hasta) throws ApiException {
        return leer(enviar("GET", "/api/v1/reportes/resumen" + rango(desde, hasta), null), new TypeReference<>() { });
    }

    /** Movimientos del periodo en formato CSV, listo para guardar en un archivo. */
    public String exportarReporteCsv(LocalDate desde, LocalDate hasta) throws ApiException {
        String csv = enviar("GET", "/api/v1/reportes/exportar" + rango(desde, hasta), null);
        return csv.startsWith("\uFEFF") ? csv.substring(1) : csv;
    }

    private static String rango(LocalDate desde, LocalDate hasta) {
        return "?desde=" + desde + "&hasta=" + hasta;
    }

    private static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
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
