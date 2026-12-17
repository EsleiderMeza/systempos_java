package com.systempos.service;

import com.systempos.dto.ReporteInventarioDTO;
import com.systempos.exception.DatoInvalidoException;
import com.systempos.model.MotivoMovimiento;
import com.systempos.model.MovimientoInventario;
import com.systempos.model.Producto;
import com.systempos.model.Proveedor;
import com.systempos.model.TipoMovimiento;
import com.systempos.repository.MovimientoInventarioRepository;
import com.systempos.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private MovimientoInventarioRepository movimientoRepository;
    @Mock
    private ProductoRepository productoRepository;

    private ReporteService servicio;
    private Producto arroz;
    private Producto leche;

    @BeforeEach
    void setUp() {
        servicio = new ReporteService(movimientoRepository, productoRepository);
        Proveedor proveedor = new Proveedor();
        proveedor.setNombre("Distribuidora ABC");
        arroz = producto(1L, "ARZ", "Arroz", 10, "2000", proveedor);
        leche = producto(2L, "LCH", "Leche", 4, "3000", null);
    }

    private static Producto producto(Long id, String codigo, String nombre, int stock, String costo, Proveedor proveedor) {
        Producto p = new Producto();
        p.setId(id);
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setStock(stock);
        p.setPrecioCompra(new BigDecimal(costo));
        p.setProveedor(proveedor);
        return p;
    }

    private static MovimientoInventario mov(Producto p, TipoMovimiento tipo, MotivoMovimiento motivo, int cantidad) {
        MovimientoInventario m = new MovimientoInventario();
        m.setProducto(p);
        m.setTipo(tipo);
        m.setCategoria(motivo);
        m.setCantidad(cantidad);
        m.setStockAnterior(0);
        m.setStockResultante(0);
        m.setFecha(LocalDateTime.of(2026, 12, 10, 9, 30));
        m.setReferencia("REF;1");
        return m;
    }

    @Test
    @DisplayName("El reporte suma unidades por tipo y agrupa las salidas por motivo")
    void agrupaPorMotivo() {
        when(movimientoRepository.findByFechaBetweenOrderByFechaDesc(any(), any())).thenReturn(List.of(
                mov(arroz, TipoMovimiento.ENTRADA, MotivoMovimiento.COMPRA, 20),
                mov(arroz, TipoMovimiento.SALIDA, MotivoMovimiento.VENTA, 7),
                mov(leche, TipoMovimiento.SALIDA, MotivoMovimiento.VENTA, 3),
                mov(leche, TipoMovimiento.SALIDA, MotivoMovimiento.VENCIMIENTO, 2),
                mov(leche, TipoMovimiento.SALIDA, null, 1)));
        when(productoRepository.findByActivo(1)).thenReturn(List.of(arroz, leche));

        ReporteInventarioDTO r = servicio.generar(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertThat(r.totalMovimientos()).isEqualTo(5);
        assertThat(r.unidadesEntrada()).isEqualTo(20);
        assertThat(r.unidadesSalida()).isEqualTo(13);
        assertThat(r.porMotivo()).extracting(ReporteInventarioDTO.LineaMotivo::motivo)
                .contains("Venta", "Vencimiento", "Otra salida", "Compra");
        assertThat(r.porMotivo()).filteredOn(l -> l.motivo().equals("Venta"))
                .singleElement().satisfies(l -> {
                    assertThat(l.unidades()).isEqualTo(10);
                    assertThat(l.movimientos()).isEqualTo(2);
                });
        assertThat(r.productosMasMovidos().get(0).codigo()).isEqualTo("ARZ");
        assertThat(r.valorPorProveedor().get(0).proveedor()).isEqualTo("Distribuidora ABC");
        assertThat(r.valorPorProveedor().get(0).valor()).isEqualByComparingTo("20000");
    }

    @Test
    @DisplayName("El CSV tiene encabezado y no rompe columnas con punto y coma")
    void exportaCsv() {
        when(movimientoRepository.findByFechaBetweenOrderByFechaDesc(any(), any()))
                .thenReturn(List.of(mov(arroz, TipoMovimiento.SALIDA, MotivoMovimiento.DANO, 2)));

        String csv = servicio.exportarCsv(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        String[] lineas = csv.split("\n");

        assertThat(lineas).hasSize(2);
        assertThat(lineas[0]).startsWith("fecha;codigo;producto;tipo;motivo");
        assertThat(lineas[1].split(";", -1)).hasSize(lineas[0].split(";").length);
        assertThat(lineas[1]).contains("Daño").contains("REF,1");
    }

    @Test
    @DisplayName("Un rango con 'desde' posterior a 'hasta' es inválido")
    void rangoInvalido() {
        assertThatThrownBy(() -> servicio.generar(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)))
                .isInstanceOf(DatoInvalidoException.class);
    }
}
