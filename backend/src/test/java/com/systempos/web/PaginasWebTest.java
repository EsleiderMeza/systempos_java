package com.systempos.web;

import com.systempos.model.Producto;
import com.systempos.repository.MovimientoInventarioRepository;
import com.systempos.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Prueba de humo de la interfaz web: cada módulo del menú responde y las reglas de acceso se cumplen.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PaginasWebTest {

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
        p.setCodigo("LECHE-1");
        p.setNombre("Leche 1 L");
        p.setPrecioCompra(new BigDecimal("3000"));
        p.setPrecioVenta(new BigDecimal("4200"));
        p.setStock(8);
        p.setStockMinimo(5);
        productoId = productoRepository.save(p).getId();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/dashboard", "/inventario", "/inventario/movimientos", "/inventario/stock-bajo",
            "/inventario/sin-stock", "/proveedores", "/reportes", "/productos/nuevo", "/usuarios"})
    @WithMockUser(username = "admin", roles = "ADMIN")
    void cadaModuloRespondeAlAdministrador(String ruta) throws Exception {
        mvc.perform(get(ruta)).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "bodega", roles = "OPERADOR")
    void unOperadorNoEntraAUsuarios() throws Exception {
        mvc.perform(get("/usuarios")).andExpect(status().isForbidden());
        mvc.perform(get("/inventario")).andExpect(status().isOk());
    }

    @Test
    void sinSesionRedirigeAlLogin() throws Exception {
        mvc.perform(get("/inventario")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "bodega", roles = "OPERADOR")
    void registrarSalidaPorDanoDesdeLaWeb() throws Exception {
        mvc.perform(post("/inventario/movimientos").with(csrf())
                        .param("productoId", productoId.toString())
                        .param("tipo", "SALIDA")
                        .param("categoria", "DANO")
                        .param("cantidad", "3")
                        .param("referencia", "ACTA-1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensaje"));

        assertThat(productoRepository.findById(productoId).orElseThrow().getStock()).isEqualTo(5);
        assertThat(movimientoRepository.findAll()).singleElement()
                .satisfies(m -> assertThat(m.getReferencia()).isEqualTo("ACTA-1"));
    }

    @Test
    @WithMockUser(username = "bodega", roles = "OPERADOR")
    void motivoEquivocadoMuestraError() throws Exception {
        mvc.perform(post("/inventario/movimientos").with(csrf())
                        .param("productoId", productoId.toString())
                        .param("tipo", "ENTRADA")
                        .param("categoria", "VENTA")
                        .param("cantidad", "3"))
                .andExpect(flash().attributeExists("error"));

        assertThat(productoRepository.findById(productoId).orElseThrow().getStock()).isEqualTo(8);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void exportarReporteCsv() throws Exception {
        mvc.perform(get("/reportes/exportar"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("attachment")));
    }
}
