package com.systempos.api;

import com.systempos.model.Producto;
import com.systempos.repository.MovimientoInventarioRepository;
import com.systempos.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class InventarioApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ProductoRepository productoRepository;
    @Autowired
    private MovimientoInventarioRepository movimientoRepository;

    private Long productoId;

    @BeforeEach
    void setUp() {
        movimientoRepository.deleteAll();
        productoRepository.deleteAll();
        Producto p = new Producto();
        p.setCodigo("ARROZ-500");
        p.setNombre("Arroz 500 g");
        p.setPrecioCompra(new BigDecimal("2000"));
        p.setPrecioVenta(new BigDecimal("2800"));
        p.setStock(10);
        p.setStockMinimo(5);
        productoId = productoRepository.save(p).getId();
    }

    @Test
    void sinCredencialesResponde401() throws Exception {
        mvc.perform(get("/api/v1/productos")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "bodega")
    void listaYBuscaProductos() throws Exception {
        mvc.perform(get("/api/v1/productos").param("buscar", "arroz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("ARROZ-500"));
    }

    @Test
    @WithMockUser(username = "bodega")
    void registraSalidaYConsultaKardex() throws Exception {
        String salida = """
                {"productoId": %d, "tipo": "SALIDA", "cantidad": 6, "motivo": "Despacho"}
                """.formatted(productoId);

        mvc.perform(post("/api/v1/inventario/movimientos")
                        .contentType(MediaType.APPLICATION_JSON).content(salida))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stock").value(4));

        mvc.perform(get("/api/v1/inventario/movimientos/producto/" + productoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("SALIDA"))
                .andExpect(jsonPath("$[0].usuario").value("bodega"));

        mvc.perform(get("/api/v1/inventario/stock-bajo"))
                .andExpect(jsonPath("$[0].codigo").value("ARROZ-500"));
    }

    @Test
    @WithMockUser
    void salidaSinStockSuficienteResponde422() throws Exception {
        String salida = """
                {"productoId": %d, "tipo": "SALIDA", "cantidad": 99}
                """.formatted(productoId);

        mvc.perform(post("/api/v1/inventario/movimientos")
                        .contentType(MediaType.APPLICATION_JSON).content(salida))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    @WithMockUser
    void peticionIncompletaResponde400() throws Exception {
        mvc.perform(post("/api/v1/inventario/movimientos")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tipo\":\"ENTRADA\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void productoInexistenteResponde404() throws Exception {
        mvc.perform(get("/api/v1/productos/999999")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "OPERADOR")
    void soloAdminPuedeDesactivarProductos() throws Exception {
        mvc.perform(delete("/api/v1/productos/" + productoId)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "bodega")
    void salidaConMotivoYReferenciaQuedaEnElReporte() throws Exception {
        String salida = """
                {"productoId": %d, "tipo": "SALIDA", "cantidad": 2, "categoria": "VENCIMIENTO", "referencia": "ACTA-5"}
                """.formatted(productoId);
        mvc.perform(post("/api/v1/inventario/movimientos")
                        .contentType(MediaType.APPLICATION_JSON).content(salida))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/inventario/movimientos/producto/" + productoId))
                .andExpect(jsonPath("$[0].categoria").value("VENCIMIENTO"))
                .andExpect(jsonPath("$[0].referencia").value("ACTA-5"))
                .andExpect(jsonPath("$[0].motivoEtiqueta").value("Vencimiento"));
        mvc.perform(get("/api/v1/reportes/exportar"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ACTA-5")));
        mvc.perform(get("/api/v1/reportes/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidadesSalida").value(2))
                .andExpect(jsonPath("$.porMotivo[0].motivo").value("Vencimiento"));
    }

    @Test
    @WithMockUser
    void catalogoDeMotivosYFechaInvalida() throws Exception {
        mvc.perform(get("/api/v1/inventario/motivos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo == 'DANO')].etiqueta").value("Daño"));
        mvc.perform(get("/api/v1/reportes/resumen").param("desde", "ayer"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'desde' no tiene un valor válido"));
    }

    @Test
    @WithMockUser(username = "bodega")
    void crearProductoConStockInicialYEditarSinCambiarStock() throws Exception {
        String nuevo = """
                {"codigo": "SAL-1", "nombre": "Sal 1 kg", "precioCompra": 1500, "precioVenta": 2000,
                 "stockMinimo": 3, "stockInicial": 12}
                """;
        String respuesta = mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(nuevo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stock").value(12))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(respuesta.replaceAll(".*?\"id\":(\\d+).*", "$1"));

        mvc.perform(get("/api/v1/inventario/movimientos/producto/" + id))
                .andExpect(jsonPath("$[0].categoria").value("COMPRA"))
                .andExpect(jsonPath("$[0].usuario").value("bodega"));

        String cambios = """
                {"codigo": "SAL-1", "nombre": "Sal refinada 1 kg", "precioCompra": 1500, "precioVenta": 2100,
                 "stockMinimo": 3, "stock": 999}
                """;
        mvc.perform(put("/api/v1/productos/" + id).contentType(MediaType.APPLICATION_JSON).content(cambios))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Sal refinada 1 kg"))
                .andExpect(jsonPath("$.stock").value(12));

        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(nuevo))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void proveedoresCrudPorApi() throws Exception {
        String proveedor = """
                {"nombre": "Lácteos Sur", "documento": "900111", "telefono": "3001234567", "direccion": "Calle 1"}
                """;
        String respuesta = mvc.perform(post("/api/v1/proveedores").contentType(MediaType.APPLICATION_JSON).content(proveedor))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(respuesta.replaceAll(".*?\"id\":(\\d+).*", "$1"));

        mvc.perform(get("/api/v1/proveedores")).andExpect(jsonPath("$[?(@.nombre == 'Lácteos Sur')]").exists());
        mvc.perform(delete("/api/v1/proveedores/" + id)).andExpect(status().isNoContent());
    }
}
