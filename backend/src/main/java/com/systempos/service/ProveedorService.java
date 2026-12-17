package com.systempos.service;

import com.systempos.exception.DatoInvalidoException;
import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.model.Proveedor;
import com.systempos.repository.ProductoRepository;
import com.systempos.repository.ProveedorRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final ProductoRepository productoRepository;

    public ProveedorService(ProveedorRepository proveedorRepository, ProductoRepository productoRepository) {
        this.proveedorRepository = proveedorRepository;
        this.productoRepository = productoRepository;
    }

    public List<Proveedor> obtenerTodos() {
        return proveedorRepository.findAll();
    }

    public Optional<Proveedor> obtenerPorId(Long id) {
        return proveedorRepository.findById(id);
    }

    public long contar() {
        return proveedorRepository.count();
    }

    public long contarProductos(Long proveedorId) {
        return productoRepository.countByProveedorId(proveedorId);
    }

    public Proveedor guardar(Proveedor proveedor) {
        if (proveedor.getNombre() == null || proveedor.getNombre().isBlank()) {
            throw new DatoInvalidoException("El nombre del proveedor es obligatorio");
        }
        if (proveedor.getId() != null) {
            Proveedor existente = proveedorRepository.findById(proveedor.getId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor", proveedor.getId()));
            proveedor.setCreadoEn(existente.getCreadoEn());
        }
        return proveedorRepository.save(proveedor);
    }

    /** Solo se elimina un proveedor sin productos asociados, para no dejar productos huérfanos. */
    public void eliminar(Long id) {
        long productos = contarProductos(id);
        if (productos > 0) {
            throw new DatoInvalidoException("No se puede eliminar: el proveedor tiene " + productos + " producto(s)");
        }
        proveedorRepository.deleteById(id);
    }
}
