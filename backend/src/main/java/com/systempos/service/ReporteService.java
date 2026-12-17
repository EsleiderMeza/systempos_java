package com.systempos.service;

import com.systempos.dto.ReporteInventarioDTO;
import com.systempos.dto.ReporteInventarioDTO.LineaMotivo;
import com.systempos.dto.ReporteInventarioDTO.LineaProducto;
import com.systempos.dto.ReporteInventarioDTO.LineaProveedor;
import com.systempos.exception.DatoInvalidoException;
import com.systempos.model.MotivoMovimiento;
import com.systempos.model.MovimientoInventario;
import com.systempos.model.Producto;
import com.systempos.model.TipoMovimiento;
import com.systempos.repository.MovimientoInventarioRepository;
import com.systempos.repository.ProductoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Reportes de inventario: movimientos por motivo, productos con más rotación
 * y valor del inventario por proveedor.
 */
@Service
public class ReporteService {

    private static final int TOP_PRODUCTOS = 10;
    private static final String SIN_PROVEEDOR = "Sin proveedor";
    private static final DateTimeFormatter FECHA_CSV = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MovimientoInventarioRepository movimientoRepository;
    private final ProductoRepository productoRepository;

    public ReporteService(MovimientoInventarioRepository movimientoRepository, ProductoRepository productoRepository) {
        this.movimientoRepository = movimientoRepository;
        this.productoRepository = productoRepository;
    }

    public List<MovimientoInventario> movimientosEnRango(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return movimientoRepository.findByFechaBetweenOrderByFechaDesc(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
    }

    public ReporteInventarioDTO generar(LocalDate desde, LocalDate hasta) {
        List<MovimientoInventario> movimientos = movimientosEnRango(desde, hasta);
        return new ReporteInventarioDTO(
                desde, hasta,
                movimientos.size(),
                unidades(movimientos, TipoMovimiento.ENTRADA),
                unidades(movimientos, TipoMovimiento.SALIDA),
                movimientos.stream().filter(m -> m.getTipo() == TipoMovimiento.AJUSTE).count(),
                porMotivo(movimientos),
                productosMasMovidos(movimientos),
                valorPorProveedor(productoRepository.findByActivo(1)));
    }

    public String exportarCsv(LocalDate desde, LocalDate hasta) {
        StringBuilder csv = new StringBuilder("fecha;codigo;producto;tipo;motivo;cantidad;stock_anterior;stock_resultante;referencia;detalle;usuario\n");
        for (MovimientoInventario m : movimientosEnRango(desde, hasta)) {
            csv.append(String.join(";",
                    m.getFecha().format(FECHA_CSV),
                    celda(m.getProducto().getCodigo()),
                    celda(m.getProducto().getNombre()),
                    m.getTipo().name(),
                    m.getCategoria() == null ? "" : celda(m.getCategoria().getEtiqueta()),
                    String.valueOf(m.getCantidad()),
                    String.valueOf(m.getStockAnterior()),
                    String.valueOf(m.getStockResultante()),
                    celda(m.getReferencia()),
                    celda(m.getMotivo()),
                    celda(m.getUsuario()))).append('\n');
        }
        return csv.toString();
    }

    List<LineaMotivo> porMotivo(List<MovimientoInventario> movimientos) {
        Map<MotivoMovimiento, List<MovimientoInventario>> agrupados = movimientos.stream()
                .collect(Collectors.groupingBy(this::motivoDe, LinkedHashMap::new, Collectors.toList()));
        return agrupados.entrySet().stream()
                .map(e -> new LineaMotivo(e.getKey().getTipo().name(), e.getKey().getEtiqueta(),
                        e.getValue().stream().mapToLong(MovimientoInventario::getCantidad).sum(),
                        e.getValue().size()))
                .sorted(Comparator.comparing(LineaMotivo::tipo).thenComparing(LineaMotivo::unidades, Comparator.reverseOrder()))
                .toList();
    }

    List<LineaProducto> productosMasMovidos(List<MovimientoInventario> movimientos) {
        Map<Producto, List<MovimientoInventario>> porProducto = movimientos.stream()
                .filter(m -> m.getTipo() != TipoMovimiento.AJUSTE)
                .collect(Collectors.groupingBy(MovimientoInventario::getProducto));
        return porProducto.entrySet().stream()
                .map(e -> new LineaProducto(e.getKey().getCodigo(), e.getKey().getNombre(),
                        unidades(e.getValue(), TipoMovimiento.ENTRADA), unidades(e.getValue(), TipoMovimiento.SALIDA)))
                .sorted(Comparator.comparingLong(LineaProducto::total).reversed())
                .limit(TOP_PRODUCTOS)
                .toList();
    }

    List<LineaProveedor> valorPorProveedor(List<Producto> productos) {
        Map<String, List<Producto>> porProveedor = productos.stream()
                .collect(Collectors.groupingBy(p -> p.getProveedor() == null ? SIN_PROVEEDOR : p.getProveedor().getNombre()));
        return porProveedor.entrySet().stream()
                .map(e -> new LineaProveedor(e.getKey(), e.getValue().size(), e.getValue().stream()
                        .map(p -> (p.getPrecioCompra() == null ? BigDecimal.ZERO : p.getPrecioCompra())
                                .multiply(BigDecimal.valueOf(p.getStock() == null ? 0 : p.getStock())))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)))
                .sorted(Comparator.comparing(LineaProveedor::valor).reversed())
                .toList();
    }

    private MotivoMovimiento motivoDe(MovimientoInventario m) {
        return m.getCategoria() != null ? m.getCategoria() : MotivoMovimiento.porDefecto(m.getTipo());
    }

    private static long unidades(List<MovimientoInventario> movimientos, TipoMovimiento tipo) {
        return movimientos.stream().filter(m -> m.getTipo() == tipo).mapToLong(MovimientoInventario::getCantidad).sum();
    }

    private static void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new DatoInvalidoException("El rango de fechas no es válido");
        }
    }

    private static String celda(String valor) {
        return valor == null ? "" : valor.replace(";", ",").replace("\n", " ");
    }
}
