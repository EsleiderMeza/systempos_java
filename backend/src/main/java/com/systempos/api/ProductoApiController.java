package com.systempos.api;

import com.systempos.dto.ProductoRequest;
import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.model.Producto;
import com.systempos.service.ProductoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/**
 * API REST de productos, consumida por la app de escritorio y la app móvil.
 */
@RestController
@RequestMapping("/api/v1/productos")
@CrossOrigin(origins = "*")
public class ProductoApiController {

    private final ProductoService productoService;

    public ProductoApiController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public List<Producto> listar(@RequestParam(required = false) String buscar) {
        if (buscar == null || buscar.isBlank()) {
            return productoService.obtenerTodos();
        }
        return productoService.buscar(buscar.trim());
    }

    @GetMapping("/{id}")
    public Producto obtener(@PathVariable Long id) {
        return productoService.obtenerPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
    }

    @GetMapping("/codigo/{codigo}")
    public Producto obtenerPorCodigo(@PathVariable String codigo) {
        return productoService.buscarPorCodigo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto con código", codigo));
    }

    @PostMapping
    public ResponseEntity<Producto> crear(@RequestBody ProductoRequest datos, Principal principal) {
        Producto creado = productoService.guardarDesdeFormulario(datos.aProducto(null), datos.proveedorId(),
                datos.stockInicial(), principal == null ? null : principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /** Actualiza los datos del catálogo; el stock solo cambia mediante movimientos. */
    @PutMapping("/{id}")
    public Producto actualizar(@PathVariable Long id, @RequestBody ProductoRequest datos) {
        obtener(id);
        return productoService.guardarDesdeFormulario(datos.aProducto(id), datos.proveedorId(), null, null);
    }

    /** Activa o desactiva un producto (desactivar conserva su historial). */
    @PutMapping("/{id}/estado")
    public Producto cambiarEstado(@PathVariable Long id, @RequestParam boolean activo) {
        return productoService.cambiarEstado(id, activo);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        productoService.cambiarEstado(id, false);
        return ResponseEntity.noContent().build();
    }
}
