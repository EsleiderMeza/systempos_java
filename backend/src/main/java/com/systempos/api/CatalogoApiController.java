package com.systempos.api;

import com.systempos.dto.ReporteInventarioDTO;
import com.systempos.model.MotivoMovimiento;
import com.systempos.model.Proveedor;
import com.systempos.service.ProveedorService;
import com.systempos.service.ReporteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Datos de apoyo para las apps: motivos de movimiento, proveedores y reportes.
 */
@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class CatalogoApiController {

    private final ProveedorService proveedorService;
    private final ReporteService reporteService;

    public CatalogoApiController(ProveedorService proveedorService, ReporteService reporteService) {
        this.proveedorService = proveedorService;
        this.reporteService = reporteService;
    }

    /** Motivo disponible para un tipo de movimiento. */
    public record MotivoDTO(String codigo, String etiqueta, String tipo) {
    }

    @GetMapping("/inventario/motivos")
    public List<MotivoDTO> motivos() {
        return Arrays.stream(MotivoMovimiento.values())
                .map(m -> new MotivoDTO(m.name(), m.getEtiqueta(), m.getTipo().name()))
                .toList();
    }

    @GetMapping("/proveedores")
    public List<Proveedor> proveedores() {
        return proveedorService.obtenerTodos();
    }

    @GetMapping("/reportes/resumen")
    public ReporteInventarioDTO reporte(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        // Por defecto, los últimos 30 días (igual que la vista web)
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        return reporteService.generar(desde == null ? fin.minusDays(30) : desde, fin);
    }
}
