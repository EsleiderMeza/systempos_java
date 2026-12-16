package com.systempos.api;

import com.systempos.exception.DatoInvalidoException;
import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.model.Producto;
import com.systempos.service.ProductoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<Producto> crear(@RequestBody Producto producto) {
        producto.setId(null);
        if (productoService.existeCodigo(producto.getCodigo())) {
            throw new DatoInvalidoException("Ya existe un producto con el código " + producto.getCodigo());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.guardar(producto));
    }

    @PutMapping("/{id}")
    public Producto actualizar(@PathVariable Long id, @RequestBody Producto cambios) {
        Producto existente = obtener(id);
        cambios.setId(existente.getId());
        cambios.setStock(existente.getStock()); // el stock solo cambia mediante movimientos
        cambios.setCreadoEn(existente.getCreadoEn());
        cambios.setCreatedAt(existente.getCreatedAt());
        return productoService.guardar(cambios);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        Producto producto = obtener(id);
        producto.setActivo(0);
        productoService.guardar(producto);
        return ResponseEntity.noContent().build();
    }
}
