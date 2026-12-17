package com.systempos.controller;

import com.systempos.dto.MovimientoRequest;
import com.systempos.model.MotivoMovimiento;
import com.systempos.model.MovimientoInventario;
import com.systempos.model.Producto;
import com.systempos.model.TipoMovimiento;
import com.systempos.service.InventarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Vistas web del inventario: existencias, movimientos (kardex) y alertas.
 */
@Controller
@RequestMapping("/inventario")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping
    public String mostrarInventario(Model model) {
        model.addAttribute("inventario", inventarioService.obtenerInventarioCompleto());
        model.addAttribute("resumen", inventarioService.obtenerResumen());
        return "pages/inventario";
    }

    @GetMapping("/movimientos")
    public String verMovimientos(@RequestParam(required = false) Long producto, Model model) {
        prepararFormularioMovimiento(model, producto);
        model.addAttribute("movimientos", inventarioService.obtenerUltimosMovimientos());
        model.addAttribute("titulo", "Últimos movimientos");
        return "pages/movimientos";
    }

    @GetMapping("/kardex/{productoId}")
    public String verKardex(@PathVariable Long productoId, Model model) {
        prepararFormularioMovimiento(model, productoId);
        List<MovimientoInventario> kardex = inventarioService.obtenerKardex(productoId);
        model.addAttribute("movimientos", kardex);
        model.addAttribute("titulo", kardex.isEmpty() ? "Kardex del producto"
                : "Kardex de " + kardex.get(0).getProducto().getNombre());
        return "pages/movimientos";
    }

    @PostMapping("/movimientos")
    public String registrarMovimiento(@RequestParam Long productoId,
                                      @RequestParam TipoMovimiento tipo,
                                      @RequestParam Integer cantidad,
                                      @RequestParam(required = false) MotivoMovimiento categoria,
                                      @RequestParam(required = false) String motivo,
                                      @RequestParam(required = false) String referencia,
                                      Principal principal,
                                      RedirectAttributes redirectAttributes) {
        try {
            Producto producto = inventarioService.registrarMovimiento(
                    new MovimientoRequest(productoId, tipo, cantidad, categoria, motivo, referencia),
                    principal == null ? null : principal.getName());
            redirectAttributes.addFlashAttribute("mensaje",
                    "Movimiento registrado. Stock actual de " + producto.getNombre() + ": " + producto.getStock());
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inventario/kardex/" + productoId;
    }

    @GetMapping("/stock-bajo")
    public String verStockBajo(Model model) {
        model.addAttribute("productos", inventarioService.obtenerProductosStockBajo());
        model.addAttribute("filtro", "bajo");
        return "pages/inventario-alertas";
    }

    @GetMapping("/sin-stock")
    public String verSinStock(Model model) {
        model.addAttribute("productos", inventarioService.obtenerProductosSinStock());
        model.addAttribute("filtro", "agotados");
        return "pages/inventario-alertas";
    }

    private void prepararFormularioMovimiento(Model model, Long productoSeleccionado) {
        List<Producto> productos = inventarioService.obtenerProductosActivos();
        Map<TipoMovimiento, List<MotivoMovimiento>> motivos = Arrays.stream(TipoMovimiento.values())
                .collect(Collectors.toMap(Function.identity(), MotivoMovimiento::delTipo));
        model.addAttribute("productos", productos);
        model.addAttribute("tipos", TipoMovimiento.values());
        model.addAttribute("motivos", MotivoMovimiento.values());
        model.addAttribute("motivosPorTipo", motivos);
        model.addAttribute("productoSeleccionado", productoSeleccionado);
    }
}
