package com.systempos.service;

import com.systempos.dto.MovimientoRequest;
import com.systempos.exception.DatoInvalidoException;
import com.systempos.model.MotivoMovimiento;
import com.systempos.model.Producto;
import com.systempos.model.TipoMovimiento;
import com.systempos.repository.ProductoRepository;
import com.systempos.repository.ProveedorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private ProveedorRepository proveedorRepository;
    @Mock
    private InventarioService inventarioService;

    private ProductoService servicio;

    @BeforeEach
    void setUp() {
        servicio = new ProductoService(productoRepository, proveedorRepository, inventarioService);
        lenient().when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            if (p.getId() == null) {
                p.setId(10L);
            }
            return p;
        });
    }

    private static Producto datos(Long id, String codigo) {
        Producto p = new Producto();
        p.setId(id);
        p.setCodigo(codigo);
        p.setNombre("Aceite 1 L");
        p.setPrecioCompra(new BigDecimal("8000"));
        p.setPrecioVenta(new BigDecimal("10500"));
        p.setStockMinimo(4);
        return p;
    }

    @Test
    @DisplayName("Un producto nuevo arranca en 0 y su stock inicial entra por el kardex como compra")
    void stockInicialComoEntrada() {
        servicio.guardarDesdeFormulario(datos(null, "ACE-1"), null, 12, "admin");

        ArgumentCaptor<MovimientoRequest> captor = ArgumentCaptor.forClass(MovimientoRequest.class);
        verify(inventarioService).registrarMovimiento(captor.capture(), eq("admin"));
        assertThat(captor.getValue().tipo()).isEqualTo(TipoMovimiento.ENTRADA);
        assertThat(captor.getValue().categoria()).isEqualTo(MotivoMovimiento.COMPRA);
        assertThat(captor.getValue().cantidad()).isEqualTo(12);
    }

    @Test
    @DisplayName("Editar un producto no cambia su stock (defecto D-06 del sistema original)")
    void editarConservaStock() {
        Producto existente = datos(5L, "ACE-1");
        existente.setStock(30);
        when(productoRepository.findById(5L)).thenReturn(Optional.of(existente));
        Producto cambios = datos(5L, "ACE-1");
        cambios.setStock(999);
        cambios.setNombre("Aceite girasol 1 L");

        Producto guardado = servicio.guardarDesdeFormulario(cambios, null, 50, "admin");

        assertThat(guardado.getStock()).isEqualTo(30);
        assertThat(guardado.getNombre()).isEqualTo("Aceite girasol 1 L");
        verifyNoInteractions(inventarioService);
    }

    @Test
    @DisplayName("No se permiten dos productos con el mismo código")
    void codigoDuplicado() {
        when(productoRepository.findByCodigo("ACE-1")).thenReturn(Optional.of(datos(7L, "ACE-1")));

        assertThatThrownBy(() -> servicio.guardarDesdeFormulario(datos(null, "ACE-1"), null, 0, "admin"))
                .isInstanceOf(DatoInvalidoException.class)
                .hasMessageContaining("ACE-1");
    }

    @Test
    @DisplayName("Precios negativos se rechazan")
    void precioNegativo() {
        Producto p = datos(null, "X-1");
        p.setPrecioVenta(new BigDecimal("-1"));

        assertThatThrownBy(() -> servicio.guardarDesdeFormulario(p, null, 0, null))
                .isInstanceOf(DatoInvalidoException.class);
        verify(productoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Eliminar un producto lo desactiva y conserva su historial")
    void desactivar() {
        when(productoRepository.findById(5L)).thenReturn(Optional.of(datos(5L, "ACE-1")));

        assertThat(servicio.cambiarEstado(5L, false).getActivo()).isZero();
        verify(productoRepository, never()).delete(any());
    }
}
