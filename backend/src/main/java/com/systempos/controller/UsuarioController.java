package com.systempos.controller;

import com.systempos.model.Usuario;
import com.systempos.service.UsuarioService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Administración de usuarios (solo rol ADMIN).
 */
@Controller
@RequestMapping("/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(Model model) {
        return vista(model, new Usuario());
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        return vista(model, usuarioService.obtener(id));
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Usuario datos,
                          @RequestParam(required = false) String nuevaClave,
                          RedirectAttributes redirectAttributes) {
        try {
            if (datos.getId() == null) {
                usuarioService.crear(datos, nuevaClave);
            } else {
                usuarioService.actualizar(datos.getId(), datos, nuevaClave);
            }
            redirectAttributes.addFlashAttribute("mensaje", "Usuario guardado: " + datos.getUsuario());
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam boolean activo,
                                Authentication auth, RedirectAttributes redirectAttributes) {
        try {
            usuarioService.cambiarEstado(id, activo, auth.getName());
            redirectAttributes.addFlashAttribute("mensaje", activo ? "Usuario activado" : "Usuario desactivado");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    private String vista(Model model, Usuario usuario) {
        model.addAttribute("usuarios", usuarioService.obtenerTodos());
        model.addAttribute("usuario", usuario);
        model.addAttribute("editando", usuario.getId() != null);
        return "pages/usuarios";
    }
}
