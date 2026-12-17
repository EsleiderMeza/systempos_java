package com.systempos.controller;

import com.systempos.service.ReporteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
@RequestMapping("/reportes")
public class ReporteController {

    private static final int DIAS_POR_DEFECTO = 30;

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping
    public String ver(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                      Model model) {
        LocalDate fin = finORHoy(hasta);
        LocalDate inicio = inicioOPorDefecto(desde, fin);
        try {
            model.addAttribute("reporte", reporteService.generar(inicio, fin));
            model.addAttribute("movimientos", reporteService.movimientosEnRango(inicio, fin));
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("desde", inicio);
        model.addAttribute("hasta", fin);
        return "pages/reportes";
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate fin = finORHoy(hasta);
        LocalDate inicio = inicioOPorDefecto(desde, fin);
        // BOM UTF-8 para que Excel muestre bien las tildes
        byte[] contenido = ("\uFEFF" + reporteService.exportarCsv(inicio, fin)).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=movimientos_" + inicio + "_" + fin + ".csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(contenido);
    }

    private static LocalDate finORHoy(LocalDate hasta) {
        return hasta == null ? LocalDate.now() : hasta;
    }

    private static LocalDate inicioOPorDefecto(LocalDate desde, LocalDate fin) {
        return desde == null ? fin.minusDays(DIAS_POR_DEFECTO) : desde;
    }
}
