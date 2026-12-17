package com.systempos.controller;

import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.model.Proveedor;
import com.systempos.service.ProveedorService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    public String listar(Model model) {
        return vista(model, new Proveedor());
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Proveedor proveedor = proveedorService.obtenerPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor", id));
        return vista(model, proveedor);
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Proveedor proveedor, RedirectAttributes redirectAttributes) {
        try {
            proveedorService.guardar(proveedor);
            redirectAttributes.addFlashAttribute("mensaje", "Proveedor guardado: " + proveedor.getNombre());
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/proveedores";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            proveedorService.eliminar(id);
            redirectAttributes.addFlashAttribute("mensaje", "Proveedor eliminado");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/proveedores";
    }

    private String vista(Model model, Proveedor proveedor) {
        List<Proveedor> proveedores = proveedorService.obtenerTodos();
        Map<Long, Long> productosPorProveedor = proveedores.stream()
                .collect(Collectors.toMap(Proveedor::getId, p -> proveedorService.contarProductos(p.getId())));
        model.addAttribute("proveedores", proveedores);
        model.addAttribute("productosPorProveedor", productosPorProveedor);
        model.addAttribute("proveedor", proveedor);
        model.addAttribute("editando", proveedor.getId() != null);
        return "pages/proveedores";
    }
}
