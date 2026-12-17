package com.systempos.service;

import com.systempos.dto.MovimientoRequest;
import com.systempos.exception.DatoInvalidoException;
import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.model.MotivoMovimiento;
import com.systempos.model.Producto;
import com.systempos.model.TipoMovimiento;
import com.systempos.repository.ProductoRepository;
import com.systempos.repository.ProveedorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Catálogo de productos. El stock nunca se modifica aquí directamente:
 * el stock inicial de un producto nuevo se registra como una ENTRADA en el kardex.
 */
@Service
public class ProductoService {

    private static final int ACTIVO = 1;
    private static final int INACTIVO = 0;

    private final ProductoRepository productoRepository;
    private final ProveedorRepository proveedorRepository;
    private final InventarioService inventarioService;

    public ProductoService(ProductoRepository productoRepository, ProveedorRepository proveedorRepository,
                           InventarioService inventarioService) {
        this.productoRepository = productoRepository;
        this.proveedorRepository = proveedorRepository;
        this.inventarioService = inventarioService;
    }

    public List<Producto> obtenerTodos() {
        return productoRepository.findAll();
    }

    public Optional<Producto> obtenerPorId(Long id) {
        return productoRepository.findById(id);
    }

    public Optional<Producto> buscarPorCodigo(String codigo) {
        return productoRepository.findByCodigo(codigo);
    }

    public boolean existeCodigo(String codigo) {
        return codigo != null && productoRepository.existsByCodigo(codigo);
    }

    public List<Producto> buscar(String texto) {
        return productoRepository.findByNombreContainingIgnoreCaseOrCodigoContainingIgnoreCase(texto, texto);
    }

    public Producto guardar(Producto producto) {
        return productoRepository.save(producto);
    }

    /**
     * Crea o actualiza un producto desde el formulario web. Conserva el stock de un producto existente.
     */
    @Transactional
    public Producto guardarDesdeFormulario(Producto datos, Long proveedorId, Integer stockInicial, String usuario) {
        validar(datos);
        boolean esNuevo = datos.getId() == null;
        Producto producto = esNuevo ? new Producto() : obtenerPorId(datos.getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", datos.getId()));

        productoRepository.findByCodigo(datos.getCodigo().trim())
                .filter(otro -> !otro.getId().equals(producto.getId()))
                .ifPresent(otro -> {
                    throw new DatoInvalidoException("Ya existe un producto con el código " + otro.getCodigo());
                });

        producto.setCodigo(datos.getCodigo().trim());
        producto.setNombre(datos.getNombre().trim());
        producto.setDescripcion(datos.getDescripcion());
        producto.setPrecioCompra(datos.getPrecioCompra());
        producto.setPrecioVenta(datos.getPrecioVenta());
        producto.setStockMinimo(datos.getStockMinimo() == null ? 0 : datos.getStockMinimo());
        producto.setProveedor(proveedorId == null ? null : proveedorRepository.findById(proveedorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor", proveedorId)));
        if (esNuevo) {
            producto.setStock(0);
            producto.setActivo(ACTIVO);
        }
        Producto guardado = productoRepository.save(producto);

        if (esNuevo && stockInicial != null && stockInicial > 0) {
            guardado = inventarioService.registrarMovimiento(new MovimientoRequest(guardado.getId(),
                    TipoMovimiento.ENTRADA, stockInicial, MotivoMovimiento.COMPRA, "Stock inicial", null), usuario);
        }
        return guardado;
    }

    public Producto cambiarEstado(Long id, boolean activo) {
        Producto producto = obtenerPorId(id).orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
        producto.setActivo(activo ? ACTIVO : INACTIVO);
        return productoRepository.save(producto);
    }

    private static void validar(Producto datos) {
        if (datos.getCodigo() == null || datos.getCodigo().isBlank()
                || datos.getNombre() == null || datos.getNombre().isBlank()) {
            throw new DatoInvalidoException("El código y el nombre son obligatorios");
        }
        if (esNegativoONulo(datos.getPrecioCompra()) || esNegativoONulo(datos.getPrecioVenta())) {
            throw new DatoInvalidoException("Los precios son obligatorios y no pueden ser negativos");
        }
        if (datos.getStockMinimo() != null && datos.getStockMinimo() < 0) {
            throw new DatoInvalidoException("El stock mínimo no puede ser negativo");
        }
    }

    private static boolean esNegativoONulo(BigDecimal valor) {
        return valor == null || valor.signum() < 0;
    }
}
