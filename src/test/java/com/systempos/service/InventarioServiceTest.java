package com.systempos.service;

import com.systempos.dto.MovimientoRequest;
import com.systempos.dto.ResumenInventarioDTO;
import com.systempos.exception.DatoInvalidoException;
import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.exception.StockInsuficienteException;
import com.systempos.model.MovimientoInventario;
import com.systempos.model.Producto;
import com.systempos.model.TipoMovimiento;
import com.systempos.repository.MovimientoInventarioRepository;
import com.systempos.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventarioServiceTest {

    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private MovimientoInventarioRepository movimientoRepository;

    private InventarioService servicio;

    @BeforeEach
    void setUp() {
        servicio = new InventarioService(productoRepository, movimientoRepository);
    }

    private static Producto producto(long id, int stock, int minimo, String compra, String venta) {
        Producto p = new Producto();
        p.setId(id);
        p.setCodigo("P" + id);
        p.setNombre("Producto " + id);
        p.setStock(stock);
        p.setStockMinimo(minimo);
        p.setPrecioCompra(new BigDecimal(compra));
        p.setPrecioVenta(new BigDecimal(venta));
        return p;
    }

    private void prepararProducto(Producto p) {
        when(productoRepository.findById(p.getId())).thenReturn(Optional.of(p));
        lenient().when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Una entrada suma la cantidad al stock y queda en el kardex")
    void entradaSumaStock() {
        Producto p = producto(1, 10, 5, "1000", "1500");
        prepararProducto(p);

        Producto resultado = servicio.registrarMovimiento(
                new MovimientoRequest(1L, TipoMovimiento.ENTRADA, 7, "Compra"), "admin");

        assertThat(resultado.getStock()).isEqualTo(17);
        ArgumentCaptor<MovimientoInventario> captor = ArgumentCaptor.forClass(MovimientoInventario.class);
        verify(movimientoRepository).save(captor.capture());
        MovimientoInventario mov = captor.getValue();
        assertThat(mov.getStockAnterior()).isEqualTo(10);
        assertThat(mov.getStockResultante()).isEqualTo(17);
        assertThat(mov.getUsuario()).isEqualTo("admin");
    }

    @Test
    @DisplayName("Una salida resta la cantidad del stock")
    void salidaRestaStock() {
        Producto p = producto(1, 10, 5, "1000", "1500");
        prepararProducto(p);

        Producto resultado = servicio.registrarMovimiento(
                new MovimientoRequest(1L, TipoMovimiento.SALIDA, 10, null), null);

        assertThat(resultado.getStock()).isZero();
    }

    @Test
    @DisplayName("Una salida mayor al stock se rechaza y no guarda nada")
    void salidaMayorAlStockFalla() {
        Producto p = producto(1, 3, 5, "1000", "1500");
        prepararProducto(p);

        assertThatThrownBy(() -> servicio.registrarMovimiento(
                new MovimientoRequest(1L, TipoMovimiento.SALIDA, 4, null), null))
                .isInstanceOf(StockInsuficienteException.class);
        verify(productoRepository, never()).save(any());
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Un ajuste fija el stock al valor indicado, incluso 0")
    void ajusteFijaStock() {
        Producto p = producto(1, 8, 5, "1000", "1500");
        prepararProducto(p);

        assertThat(servicio.actualizarStock(1L, 0).getStock()).isZero();
    }

    @Test
    @DisplayName("Entradas o salidas con cantidad 0 o negativa son inválidas")
    void cantidadInvalida() {
        Producto p = producto(1, 8, 5, "1000", "1500");

        assertThatThrownBy(() -> servicio.calcularStockResultante(p, TipoMovimiento.ENTRADA, 0))
                .isInstanceOf(DatoInvalidoException.class);
        assertThatThrownBy(() -> servicio.calcularStockResultante(p, TipoMovimiento.SALIDA, -2))
                .isInstanceOf(DatoInvalidoException.class);
        assertThatThrownBy(() -> servicio.calcularStockResultante(p, TipoMovimiento.AJUSTE, null))
                .isInstanceOf(DatoInvalidoException.class);
    }

    @Test
    @DisplayName("Un producto inexistente produce RecursoNoEncontradoException")
    void productoInexistente() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.agregarStock(99L, 5))
                .isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> servicio.obtenerKardex(99L))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("El resumen cuenta alertas y valoriza el inventario a costo y a precio de venta")
    void resumenDelInventario() {
        when(productoRepository.findAll()).thenReturn(List.of(
                producto(1, 10, 5, "1000", "1500"),
                producto(2, 5, 5, "200", "300"),
                producto(3, 0, 2, "50", "80")));

        ResumenInventarioDTO resumen = servicio.obtenerResumen();

        assertThat(resumen.totalProductos()).isEqualTo(3);
        assertThat(resumen.productosStockBajo()).isEqualTo(2);
        assertThat(resumen.productosSinStock()).isEqualTo(1);
        assertThat(resumen.valorCosto()).isEqualByComparingTo("11000");
        assertThat(resumen.valorVenta()).isEqualByComparingTo("16500");
    }

    @Test
    @DisplayName("El resumen tolera productos con stock o precio nulos")
    void resumenConNulos() {
        Producto incompleto = producto(1, 0, 5, "1000", "1500");
        incompleto.setStock(null);
        incompleto.setPrecioCompra(null);
        when(productoRepository.findAll()).thenReturn(List.of(incompleto));

        ResumenInventarioDTO resumen = servicio.obtenerResumen();

        assertThat(resumen.productosSinStock()).isEqualTo(1);
        assertThat(resumen.valorCosto()).isEqualByComparingTo("0");
    }
}
