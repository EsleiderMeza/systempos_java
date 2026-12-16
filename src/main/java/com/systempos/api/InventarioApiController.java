package com.systempos.api;

import com.systempos.dto.MovimientoRequest;
import com.systempos.dto.ResumenInventarioDTO;
import com.systempos.model.MovimientoInventario;
import com.systempos.model.Producto;
import com.systempos.service.InventarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API REST de inventario: indicadores, alertas y movimientos (kardex).
 */
@RestController
@RequestMapping("/api/v1/inventario")
@CrossOrigin(origins = "*")
public class InventarioApiController {

    private final InventarioService inventarioService;

    public InventarioApiController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping("/resumen")
    public ResumenInventarioDTO resumen() {
        return inventarioService.obtenerResumen();
    }

    @GetMapping("/stock-bajo")
    public List<Producto> stockBajo() {
        return inventarioService.obtenerProductosStockBajo();
    }

    @GetMapping("/sin-stock")
    public List<Producto> sinStock() {
        return inventarioService.obtenerProductosSinStock();
    }

    @GetMapping("/movimientos")
    public List<MovimientoInventario> ultimosMovimientos() {
        return inventarioService.obtenerUltimosMovimientos();
    }

    @GetMapping("/movimientos/producto/{productoId}")
    public List<MovimientoInventario> kardex(@PathVariable Long productoId) {
        return inventarioService.obtenerKardex(productoId);
    }

    @PostMapping("/movimientos")
    public ResponseEntity<Producto> registrarMovimiento(@Valid @RequestBody MovimientoRequest request,
                                                        Authentication autenticacion) {
        String usuario = autenticacion == null ? null : autenticacion.getName();
        Producto actualizado = inventarioService.registrarMovimiento(request, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(actualizado);
    }
}
