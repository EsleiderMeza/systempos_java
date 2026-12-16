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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * Reglas de negocio del inventario: consultas de stock, indicadores
 * y registro de movimientos (kardex).
 */
@Service
public class InventarioService {

    private static final int ACTIVO = 1;
    private static final int SIN_STOCK = 0;

    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public InventarioService(ProductoRepository productoRepository,
                             MovimientoInventarioRepository movimientoRepository) {
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
    }

    public List<Producto> obtenerInventarioCompleto() {
        return productoRepository.findAll();
    }

    public List<Producto> obtenerProductosStockBajo() {
        return productoRepository.findConStockBajo();
    }

    public List<Producto> obtenerProductosSinStock() {
        return productoRepository.findByStock(SIN_STOCK);
    }

    public List<Producto> obtenerProductosActivos() {
        return productoRepository.findByActivo(ACTIVO);
    }

    public double calcularValorTotalInventario() {
        return valorizar(productoRepository.findAll(), Producto::getPrecioCompra).doubleValue();
    }

    public double calcularValorPotencialVentas() {
        return valorizar(productoRepository.findAll(), Producto::getPrecioVenta).doubleValue();
    }

    public List<Producto> obtenerProductosMasCostosos(int limite) {
        return productoRepository.findAll().stream()
                .sorted(Comparator.comparing(Producto::getPrecioVenta).reversed())
                .limit(limite)
                .toList();
    }

    public ResumenInventarioDTO obtenerResumen() {
        List<Producto> productos = productoRepository.findAll();
        long stockBajo = productos.stream().filter(this::tieneStockBajo).count();
        long sinStock = productos.stream().filter(p -> stockDe(p) == SIN_STOCK).count();
        return new ResumenInventarioDTO(
                productos.size(),
                stockBajo,
                sinStock,
                valorizar(productos, Producto::getPrecioCompra),
                valorizar(productos, Producto::getPrecioVenta));
    }

    /** Fija el stock a un valor absoluto (usado por la vista web). */
    public Producto actualizarStock(Long productoId, Integer nuevoStock) {
        return registrarMovimiento(new MovimientoRequest(productoId, TipoMovimiento.AJUSTE, nuevoStock, "Ajuste manual"), null);
    }

    public Producto agregarStock(Long productoId, Integer cantidad) {
        return registrarMovimiento(new MovimientoRequest(productoId, TipoMovimiento.ENTRADA, cantidad, "Entrada de mercancía"), null);
    }

    public Producto reducirStock(Long productoId, Integer cantidad) {
        return registrarMovimiento(new MovimientoRequest(productoId, TipoMovimiento.SALIDA, cantidad, "Salida de mercancía"), null);
    }

    /**
     * Aplica un movimiento al stock del producto y lo deja registrado en el kardex.
     */
    @Transactional
    public Producto registrarMovimiento(MovimientoRequest request, String usuario) {
        Producto producto = buscarProducto(request.productoId());
        int stockAnterior = stockDe(producto);
        int stockResultante = calcularStockResultante(producto, request.tipo(), request.cantidad());

        producto.setStock(stockResultante);
        Producto actualizado = productoRepository.save(producto);

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(actualizado);
        movimiento.setTipo(request.tipo());
        movimiento.setCantidad(request.cantidad());
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockResultante(stockResultante);
        movimiento.setMotivo(request.motivo());
        movimiento.setUsuario(usuario);
        movimientoRepository.save(movimiento);

        return actualizado;
    }

    public List<MovimientoInventario> obtenerKardex(Long productoId) {
        buscarProducto(productoId);
        return movimientoRepository.findByProductoIdOrderByFechaDesc(productoId);
    }

    public List<MovimientoInventario> obtenerUltimosMovimientos() {
        return movimientoRepository.findTop50ByOrderByFechaDesc();
    }

    int calcularStockResultante(Producto producto, TipoMovimiento tipo, Integer cantidad) {
        if (cantidad == null || cantidad < 0) {
            throw new DatoInvalidoException("La cantidad debe ser un número mayor o igual a 0");
        }
        if (tipo != TipoMovimiento.AJUSTE && cantidad == 0) {
            throw new DatoInvalidoException("La cantidad de una entrada o salida debe ser mayor a 0");
        }
        int stockActual = stockDe(producto);
        return switch (tipo) {
            case ENTRADA -> stockActual + cantidad;
            case AJUSTE -> cantidad;
            case SALIDA -> {
                if (cantidad > stockActual) {
                    throw new StockInsuficienteException(producto.getNombre(), stockActual, cantidad);
                }
                yield stockActual - cantidad;
            }
        };
    }

    private Producto buscarProducto(Long productoId) {
        return productoRepository.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", productoId));
    }

    private boolean tieneStockBajo(Producto producto) {
        Integer minimo = producto.getStockMinimo();
        return minimo != null && stockDe(producto) <= minimo;
    }

    private static int stockDe(Producto producto) {
        return producto.getStock() == null ? 0 : producto.getStock();
    }

    private static BigDecimal valorizar(List<Producto> productos, Function<Producto, BigDecimal> precio) {
        return productos.stream()
                .filter(p -> precio.apply(p) != null)
                .map(p -> precio.apply(p).multiply(BigDecimal.valueOf(stockDe(p))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
