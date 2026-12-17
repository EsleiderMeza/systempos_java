package com.almastock.escritorio.api;

import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.TipoMovimiento;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClienteApiTest {

    /** Transporte falso que devuelve una respuesta fija y recuerda las peticiones. */
    static class TransporteFalso implements Transporte {
        final List<String> urls = new ArrayList<>();
        final List<String> cuerpos = new ArrayList<>();
        String ultimaAutorizacion;
        Respuesta respuesta;
        boolean fallarConexion;

        @Override
        public Respuesta enviar(String metodo, String url, String cuerpoJson, String autorizacion) throws IOException {
            if (fallarConexion) throw new IOException("sin red");
            urls.add(metodo + " " + url);
            cuerpos.add(cuerpoJson);
            ultimaAutorizacion = autorizacion;
            return respuesta;
        }
    }

    private static final String RESUMEN = """
            {"totalProductos":3,"productosStockBajo":1,"productosSinStock":0,"valorCosto":1500.5,"valorVenta":2000}""";

    @Test
    void iniciarSesionEnviaCredencialesBasic() throws Exception {
        TransporteFalso t = new TransporteFalso();
        t.respuesta = new Transporte.Respuesta(200, RESUMEN);
        ClienteApi api = new ClienteApi("http://servidor/", t);

        api.iniciarSesion("admin", "123");

        assertEquals("Basic YWRtaW46MTIz", t.ultimaAutorizacion);
        assertEquals("GET http://servidor/api/v1/inventario/resumen", t.urls.get(0));
    }

    @Test
    void credencialesIncorrectasDanMensajeClaro() {
        TransporteFalso t = new TransporteFalso();
        t.respuesta = new Transporte.Respuesta(401, "");
        ClienteApi api = new ClienteApi("http://servidor", t);

        ApiException e = assertThrows(ApiException.class, () -> api.iniciarSesion("x", "y"));
        assertEquals("Usuario o contraseña incorrectos", e.getMessage());
    }

    @Test
    void listarProductosCodificaLaBusqueda() throws Exception {
        TransporteFalso t = new TransporteFalso();
        t.respuesta = new Transporte.Respuesta(200, """
                [{"id":1,"codigo":"A1","nombre":"Arroz","stock":2,"stockMinimo":5,"proveedor":null}]""");
        ClienteApi api = new ClienteApi("http://servidor", t);

        List<Producto> productos = api.listarProductos("arroz blanco");

        assertEquals("GET http://servidor/api/v1/productos?buscar=arroz+blanco", t.urls.get(0));
        assertEquals(1, productos.size());
        assertEquals("STOCK BAJO", productos.get(0).getEstado());
    }

    @Test
    void errorDeNegocioMuestraElMensajeDelServidor() {
        TransporteFalso t = new TransporteFalso();
        t.respuesta = new Transporte.Respuesta(422, """
                {"status":422,"error":"Unprocessable Entity","mensaje":"Stock insuficiente para Arroz"}""");
        ClienteApi api = new ClienteApi("http://servidor", t);

        ApiException e = assertThrows(ApiException.class,
                () -> api.registrarMovimiento(1, TipoMovimiento.SALIDA, 99, "venta"));
        assertEquals("Stock insuficiente para Arroz", e.getMessage());
        assertEquals(422, e.getStatus());
        assertTrue(t.cuerpos.get(0).contains("\"tipo\":\"SALIDA\""));
    }

    @Test
    void sinConexionDaMensajeClaro() {
        TransporteFalso t = new TransporteFalso();
        t.fallarConexion = true;
        ClienteApi api = new ClienteApi("http://servidor", t);

        ApiException e = assertThrows(ApiException.class, api::obtenerResumen);
        assertTrue(e.getMessage().startsWith("No se pudo conectar"));
    }

    @Test
    void estadoDelProducto() {
        Producto p = new Producto();
        p.setStockMinimo(5);
        p.setStock(0);
        assertEquals("AGOTADO", p.getEstado());
        p.setStock(5);
        assertEquals("STOCK BAJO", p.getEstado());
        p.setStock(6);
        assertEquals("OK", p.getEstado());
    }
}
