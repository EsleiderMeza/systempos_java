package com.almastock.escritorio.api;

import com.almastock.escritorio.modelo.DatosProducto;
import com.almastock.escritorio.modelo.Motivo;
import com.almastock.escritorio.modelo.Movimiento;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.ReporteInventario;
import com.almastock.escritorio.modelo.TipoMovimiento;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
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
                () -> api.registrarMovimiento(1, TipoMovimiento.SALIDA, 99, "VENTA", null, " REM-1 "));
        assertEquals("Stock insuficiente para Arroz", e.getMessage());
        assertEquals(422, e.getStatus());
        assertTrue(t.cuerpos.get(0).contains("\"tipo\":\"SALIDA\""));
        assertTrue(t.cuerpos.get(0).contains("\"categoria\":\"VENTA\""));
        assertTrue(t.cuerpos.get(0).contains("\"referencia\":\"REM-1\""));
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

    @Test
    void crearYEditarProductoUsanPostYPut() throws Exception {
        TransporteFalso t = new TransporteFalso();
        t.respuesta = new Transporte.Respuesta(200, """
                {"id":7,"codigo":"S1","nombre":"Sal","stock":12,"activo":1,
                 "proveedor":{"id":2,"nombre":"Granos del Valle"}}""");
        ClienteApi api = new ClienteApi("http://servidor", t);
        DatosProducto datos = new DatosProducto("S1", "Sal", null, new BigDecimal("1500"),
                new BigDecimal("2000"), 3, 2L, 12);

        Producto creado = api.guardarProducto(null, datos);
        api.guardarProducto(7L, datos);

        assertEquals("POST http://servidor/api/v1/productos", t.urls.get(0));
        assertEquals("PUT http://servidor/api/v1/productos/7", t.urls.get(1));
        assertTrue(t.cuerpos.get(0).contains("\"stockInicial\":12"));
        assertEquals("Granos del Valle", creado.getNombreProveedor());
    }

    @Test
    void productoDesactivadoNoSeOfreceParaMovimientos() throws Exception {
        TransporteFalso t = new TransporteFalso();
        t.respuesta = new Transporte.Respuesta(200, """
                [{"id":1,"codigo":"A","nombre":"Activo","stock":3,"stockMinimo":1,"activo":1},
                 {"id":2,"codigo":"B","nombre":"Viejo","stock":0,"stockMinimo":1,"activo":0}]""");
        ClienteApi api = new ClienteApi("http://servidor", t);

        List<Producto> activos = api.listarProductosActivos();

        assertEquals(1, activos.size());
        Producto viejo = api.listarProductos(null).get(1);
        assertEquals("INACTIVO", viejo.getEstado());
    }

    @Test
    void leeMotivosYReporte() throws Exception {
        TransporteFalso t = new TransporteFalso();
        t.respuesta = new Transporte.Respuesta(200, """
                [{"codigo":"DANO","etiqueta":"Daño","tipo":"SALIDA"}]""");
        ClienteApi api = new ClienteApi("http://servidor", t);
        List<Motivo> motivos = api.listarMotivos();
        assertEquals(TipoMovimiento.SALIDA, motivos.get(0).tipo());
        assertEquals("Daño", motivos.get(0).toString());

        t.respuesta = new Transporte.Respuesta(200, """
                {"desde":"2026-12-01","hasta":"2026-12-31","totalMovimientos":2,"unidadesEntrada":5,
                 "unidadesSalida":3,"ajustes":0,
                 "porMotivo":[{"tipo":"SALIDA","motivo":"Venta","unidades":3,"movimientos":1}],
                 "productosMasMovidos":[],"valorPorProveedor":[{"proveedor":"Sin proveedor","productos":1,"valor":900}]}""");
        ReporteInventario r = api.obtenerReporte(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertEquals("GET http://servidor/api/v1/reportes/resumen?desde=2026-12-01&hasta=2026-12-31", t.urls.get(1));
        assertEquals(3, r.unidadesSalida());
        assertEquals("Venta", r.porMotivo().get(0).motivo());
    }

    @Test
    void movimientoMuestraMotivoYDetalle() throws Exception {
        TransporteFalso t = new TransporteFalso();
        t.respuesta = new Transporte.Respuesta(200, """
                [{"id":1,"tipo":"SALIDA","cantidad":2,"stockAnterior":5,"stockResultante":3,
                  "categoria":"DANO","motivoEtiqueta":"Daño","motivo":"caja rota","referencia":"ACTA-1"}]""");
        ClienteApi api = new ClienteApi("http://servidor", t);

        Movimiento m = api.listarMovimientos().get(0);

        assertEquals("Daño (caja rota)", m.getMotivoCompleto());
        assertEquals("ACTA-1", m.referencia());
    }
}
