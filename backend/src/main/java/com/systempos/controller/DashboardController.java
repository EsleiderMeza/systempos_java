package com.systempos.controller;

import com.systempos.service.DashboardService;
import com.systempos.service.InventarioService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Página de inicio: indicadores del inventario, alertas y últimos movimientos.
 */
@Controller
public class DashboardController {

    private static final int MOVIMIENTOS_EN_INICIO = 6;

    private final DashboardService dashboardService;
    private final InventarioService inventarioService;

    public DashboardController(DashboardService dashboardService, InventarioService inventarioService) {
        this.dashboardService = dashboardService;
        this.inventarioService = inventarioService;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model, Authentication auth) {
        model.addAttribute("usuario", auth != null ? auth.getName() : "Invitado");
        model.addAttribute("resumen", inventarioService.obtenerResumen());
        model.addAttribute("alertas", inventarioService.obtenerProductosStockBajo());
        model.addAttribute("movimientos", inventarioService.obtenerUltimosMovimientos().stream()
                .limit(MOVIMIENTOS_EN_INICIO).toList());
        model.addAttribute("totalProveedores", dashboardService.getTotalProveedores());
        return "dashboard";
    }
}
