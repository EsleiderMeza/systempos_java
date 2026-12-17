package com.systempos.controller;

import com.systempos.dto.MovimientoRequest;
import com.systempos.model.Producto;
import com.systempos.model.TipoMovimiento;
import com.systempos.service.InventarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/inventario")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    /**
     * Vista principal del inventario
     */
    @GetMapping
    public String mostrarInventario(Model model) {
        List<Producto> inventarioCompleto = inventarioService.obtenerInventarioCompleto();
        List<Producto> stockBajo = inventarioService.obtenerProductosStockBajo();
        List<Producto> sinStock = inventarioService.obtenerProductosSinStock();

        double valorTotal = inventarioService.calcularValorTotalInventario();
        double valorPotencial = inventarioService.calcularValorPotencialVentas();

        model.addAttribute("inventario", inventarioCompleto);
        model.addAttribute("stockBajo", stockBajo);
        model.addAttribute("sinStock", sinStock);
        model.addAttribute("valorTotal", valorTotal);
        model.addAttribute("valorPotencial", valorPotencial);
        model.addAttribute("totalProductos", inventarioCompleto.size());

        return "pages/inventario";
    }

    /**
     * Actualizar stock de un producto
     */
    @PostMapping("/actualizar-stock")
    public String actualizarStock(@RequestParam Long productoId,
                                  @RequestParam Integer nuevoStock,
                                  RedirectAttributes redirectAttributes) {
        try {
            inventarioService.actualizarStock(productoId, nuevoStock);
            redirectAttributes.addFlashAttribute("mensaje", "Stock actualizado exitosamente");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al actualizar stock: " + e.getMessage());
        }
        return "redirect:/inventario";
    }

    /**
     * Agregar stock a un producto
     */
    @PostMapping("/agregar-stock")
    public String agregarStock(@RequestParam Long productoId,
                               @RequestParam Integer cantidad,
                               RedirectAttributes redirectAttributes) {
        try {
            inventarioService.agregarStock(productoId, cantidad);
            redirectAttributes.addFlashAttribute("mensaje", "Stock agregado exitosamente");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al agregar stock: " + e.getMessage());
        }
        return "redirect:/inventario";
    }

    /**
     * Vista de productos con stock bajo
     */
    @GetMapping("/stock-bajo")
    public String verStockBajo(Model model) {
        List<Producto> stockBajo = inventarioService.obtenerProductosStockBajo();
        model.addAttribute("productos", stockBajo);
        model.addAttribute("titulo", "Productos con Stock Bajo");
        return "pages/inventario-alertas";
    }

    /**
     * Vista de productos sin stock
     */
    @GetMapping("/sin-stock")
    public String verSinStock(Model model) {
        List<Producto> sinStock = inventarioService.obtenerProductosSinStock();
        model.addAttribute("productos", sinStock);
        model.addAttribute("titulo", "Productos sin Stock");
        return "pages/inventario-alertas";
    }

    /**
     * Vista de movimientos: formulario para registrar entradas/salidas/ajustes
     * y los últimos movimientos registrados.
     */
    @GetMapping("/movimientos")
    public String verMovimientos(Model model) {
        model.addAttribute("productos", inventarioService.obtenerProductosActivos());
        model.addAttribute("movimientos", inventarioService.obtenerUltimosMovimientos());
        model.addAttribute("tipos", TipoMovimiento.values());
        model.addAttribute("titulo", "Últimos movimientos");
        return "pages/movimientos";
    }

    @PostMapping("/movimientos")
    public String registrarMovimiento(@RequestParam Long productoId,
                                      @RequestParam TipoMovimiento tipo,
                                      @RequestParam Integer cantidad,
                                      @RequestParam(required = false) String motivo,
                                      Principal principal,
                                      RedirectAttributes redirectAttributes) {
        try {
            String usuario = principal == null ? null : principal.getName();
            Producto producto = inventarioService.registrarMovimiento(
                    new MovimientoRequest(productoId, tipo, cantidad, motivo), usuario);
            redirectAttributes.addFlashAttribute("mensaje",
                    "Movimiento registrado. Stock actual de " + producto.getNombre() + ": " + producto.getStock());
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inventario/movimientos";
    }

    /**
     * Kardex (historial de movimientos) de un producto.
     */
    @GetMapping("/kardex/{productoId}")
    public String verKardex(@PathVariable Long productoId, Model model) {
        model.addAttribute("productos", inventarioService.obtenerProductosActivos());
        model.addAttribute("movimientos", inventarioService.obtenerKardex(productoId));
        model.addAttribute("tipos", TipoMovimiento.values());
        model.addAttribute("titulo", "Kardex del producto");
        model.addAttribute("productoSeleccionado", productoId);
        return "pages/movimientos";
    }
}
