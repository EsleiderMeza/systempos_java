package com.systempos.api;

import com.systempos.dto.ReporteInventarioDTO;
import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.model.MotivoMovimiento;
import com.systempos.model.Proveedor;
import com.systempos.service.ProveedorService;
import com.systempos.service.ReporteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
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

    @PostMapping("/proveedores")
    public ResponseEntity<Proveedor> crearProveedor(@RequestBody Proveedor proveedor) {
        proveedor.setId(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(proveedorService.guardar(proveedor));
    }

    @PutMapping("/proveedores/{id}")
    public Proveedor actualizarProveedor(@PathVariable Long id, @RequestBody Proveedor proveedor) {
        proveedorService.obtenerPorId(id).orElseThrow(() -> new RecursoNoEncontradoException("Proveedor", id));
        proveedor.setId(id);
        return proveedorService.guardar(proveedor);
    }

    /** Solo se elimina un proveedor que no tenga productos asociados. */
    @DeleteMapping("/proveedores/{id}")
    public ResponseEntity<Void> eliminarProveedor(@PathVariable Long id) {
        proveedorService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reportes/resumen")
    public ReporteInventarioDTO reporte(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        // Por defecto, los últimos 30 días (igual que la vista web)
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        return reporteService.generar(desde == null ? fin.minusDays(30) : desde, fin);
    }

    /** Movimientos del periodo en CSV (separado por punto y coma, UTF-8 con BOM para Excel). */
    @GetMapping("/reportes/exportar")
    public ResponseEntity<byte[]> exportar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        LocalDate inicio = desde == null ? fin.minusDays(30) : desde;
        byte[] contenido = ("\uFEFF" + reporteService.exportarCsv(inicio, fin)).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=movimientos_" + inicio + "_" + fin + ".csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(contenido);
    }
}
