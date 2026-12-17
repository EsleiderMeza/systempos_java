package com.systempos.controller;

import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.model.Producto;
import com.systempos.service.ProductoService;
import com.systempos.service.ProveedorService;
import org.springframework.stereotype.Controller;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Alta, edición y desactivación de productos. El stock no se edita aquí:
 * solo cambia con movimientos, para que todo quede en el kardex.
 */
@Controller
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoService productoService;
    private final ProveedorService proveedorService;

    public ProductoController(ProductoService productoService, ProveedorService proveedorService) {
        this.productoService = productoService;
        this.proveedorService = proveedorService;
    }

    @GetMapping
    public String listar() {
        return "redirect:/inventario";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Producto producto = new Producto();
        return formulario(model, producto);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        return formulario(model, buscar(id));
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Producto datos,
                          @RequestParam(required = false) Long proveedorId,
                          @RequestParam(required = false) Integer stockInicial,
                          Principal principal,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        try {
            Producto guardado = productoService.guardarDesdeFormulario(datos, proveedorId, stockInicial,
                    principal == null ? null : principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Producto guardado: " + guardado.getNombre());
            return "redirect:/inventario";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return formulario(model, datos);
        }
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam boolean activo,
                                RedirectAttributes redirectAttributes) {
        Producto producto = productoService.cambiarEstado(id, activo);
        redirectAttributes.addFlashAttribute("mensaje",
                producto.getNombre() + (activo ? " activado" : " desactivado; su historial se conserva"));
        return "redirect:/inventario";
    }

    private String formulario(Model model, Producto producto) {
        model.addAttribute("producto", producto);
        model.addAttribute("proveedores", proveedorService.obtenerTodos());
        model.addAttribute("editando", producto.getId() != null);
        return "pages/producto-form";
    }

    private Producto buscar(Long id) {
        return productoService.obtenerPorId(id).orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
    }
}
