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
            api.registrarMovimiento(SolicitudMovimiento(1, TipoMovimiento.SALIDA, 9, "venta"))
            fail("Debía lanzar ApiException")
        } catch (e: ApiException) {
            assertEquals(422, e.status)
            assertEquals("Stock insuficiente para Azúcar", e.message)
        }
        assertTrue(servidor.takeRequest().body.readUtf8().contains("\"tipo\":\"SALIDA\""))
    }

    @Test
    fun estadosDeStock() {
        assertEquals(EstadoStock.OK, Producto(1, stock = 10, stockMinimo = 5).estado)
        assertEquals(EstadoStock.STOCK_BAJO, Producto(1, stock = 5, stockMinimo = 5).estado)
        assertEquals(EstadoStock.AGOTADO, Producto(1, stock = 0, stockMinimo = 5).estado)
    }
}
