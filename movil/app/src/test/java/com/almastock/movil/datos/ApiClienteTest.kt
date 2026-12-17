package com.almastock.movil.datos

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class ApiClienteTest {

    private lateinit var servidor: MockWebServer
    private lateinit var api: ApiCliente

    private val resumen = """{"totalProductos":5,"productosStockBajo":2,"productosSinStock":1,"valorCosto":326700.0,"valorVenta":437500.0}"""

    @Before
    fun setUp() {
        servidor = MockWebServer()
        servidor.start()
        api = ApiCliente(servidor.url("/").toString())
    }

    @After
    fun tearDown() = servidor.shutdown()

    @Test
    fun iniciarSesionEnviaBasicAuth() = runTest {
        servidor.enqueue(MockResponse().setBody(resumen))
        api.iniciarSesion("demo", "demo123")
        val peticion = servidor.takeRequest()
        assertEquals("/api/v1/inventario/resumen", peticion.path)
        assertEquals("Basic ZGVtbzpkZW1vMTIz", peticion.getHeader("Authorization"))
    }

    @Test
    fun credencialesIncorrectas() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(401))
        try {
            api.iniciarSesion("x", "y")
            fail("Debía lanzar ApiException")
        } catch (e: ApiException) {
            assertEquals("Usuario o contraseña incorrectos", e.message)
        }
    }

    @Test
    fun listarProductosIgnoraCamposDesconocidos() = runTest {
        servidor.enqueue(MockResponse().setBody(
            """[{"id":1,"codigo":"7701003","nombre":"Azúcar","stock":0,"stockMinimo":5,"proveedor":null,"imagen":null}]"""))
        val productos = api.listarProductos("azu car")
        assertEquals("/api/v1/productos?buscar=azu%20car", servidor.takeRequest().path)
        assertEquals(EstadoStock.AGOTADO, productos.single().estado)
    }

    @Test
    fun registrarMovimientoMuestraErrorDeNegocio() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(422)
            .setBody("""{"status":422,"mensaje":"Stock insuficiente para Azúcar"}"""))
        try {
            api.registrarMovimiento(SolicitudMovimiento(1, TipoMovimiento.SALIDA, 9, categoria = "VENTA", referencia = "REM-1"))
            fail("Debía lanzar ApiException")
        } catch (e: ApiException) {
            assertEquals(422, e.status)
            assertEquals("Stock insuficiente para Azúcar", e.message)
        }
        val cuerpo = servidor.takeRequest().body.readUtf8()
        assertTrue(cuerpo.contains("\"tipo\":\"SALIDA\""))
        assertTrue(cuerpo.contains("\"categoria\":\"VENTA\""))
        assertTrue(cuerpo.contains("\"referencia\":\"REM-1\""))
    }

    @Test
    fun estadosDeStock() {
        assertEquals(EstadoStock.OK, Producto(1, stock = 10, stockMinimo = 5).estado)
        assertEquals(EstadoStock.STOCK_BAJO, Producto(1, stock = 5, stockMinimo = 5).estado)
        assertEquals(EstadoStock.AGOTADO, Producto(1, stock = 0, stockMinimo = 5).estado)
    }

    @Test
    fun productoInactivoYConProveedor() {
        val p = Producto(1, stock = 10, stockMinimo = 5, activo = 0, proveedor = Proveedor(2, "Granos"))
        assertEquals(EstadoStock.INACTIVO, p.estado)
    }

    @Test
    fun crearYEditarProductoUsanPostYPut() = runTest {
        val respuesta = """{"id":7,"codigo":"S1","nombre":"Sal","stock":12,"activo":1}"""
        servidor.enqueue(MockResponse().setBody(respuesta))
        servidor.enqueue(MockResponse().setBody(respuesta))
        val datos = DatosProducto("S1", "Sal", null, 1500.0, 2000.0, 3, proveedorId = 2, stockInicial = 12)

        api.guardarProducto(null, datos)
        api.guardarProducto(7, datos)

        val crear = servidor.takeRequest()
        assertEquals("POST", crear.method)
        assertTrue(crear.body.readUtf8().contains("\"stockInicial\":12"))
        val editar = servidor.takeRequest()
        assertEquals("PUT", editar.method)
        assertEquals("/api/v1/productos/7", editar.path)
    }

    @Test
    fun leeMotivosMovimientosYReporte() = runTest {
        servidor.enqueue(MockResponse().setBody("""[{"codigo":"DANO","etiqueta":"Daño","tipo":"SALIDA"}]"""))
        servidor.enqueue(MockResponse().setBody(
            """[{"id":1,"tipo":"SALIDA","cantidad":2,"stockAnterior":5,"stockResultante":3,
                "categoria":"DANO","motivoEtiqueta":"Daño","referencia":"ACTA-1","fecha":"2026-12-17T01:32:29"}]"""))
        servidor.enqueue(MockResponse().setBody(
            """{"totalMovimientos":2,"unidadesSalida":3,
                "porMotivo":[{"tipo":"SALIDA","motivo":"Venta","unidades":3,"movimientos":1}],
                "valorPorProveedor":[{"proveedor":"Sin proveedor","productos":1,"valor":900.0}]}"""))

        assertEquals(TipoMovimiento.SALIDA, api.listarMotivos().single().tipo)
        assertEquals("Daño", api.listarMovimientos().single().motivoEtiqueta)
        val reporte = api.obtenerReporte("2026-12-01", "2026-12-31")
        servidor.takeRequest(); servidor.takeRequest()
        assertEquals("/api/v1/reportes/resumen?desde=2026-12-01&hasta=2026-12-31", servidor.takeRequest().path)
        assertEquals(3, reporte.unidadesSalida)
        assertEquals("Venta", reporte.porMotivo.single().motivo)
    }

    @Test
    fun desactivarProductoEnviaPutConParametro() = runTest {
        servidor.enqueue(MockResponse().setBody("""{"id":3,"activo":0}"""))
        val p = api.cambiarEstadoProducto(3, false)
        assertEquals("/api/v1/productos/3/estado?activo=false", servidor.takeRequest().path)
        assertEquals(EstadoStock.INACTIVO, p.estado)
    }
}
