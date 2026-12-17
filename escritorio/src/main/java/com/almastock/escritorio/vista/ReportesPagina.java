package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.ReporteInventario;
import com.almastock.escritorio.modelo.ReporteInventario.LineaMotivo;
import com.almastock.escritorio.modelo.ReporteInventario.LineaProducto;
import com.almastock.escritorio.modelo.ReporteInventario.LineaProveedor;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

import static com.almastock.escritorio.vista.Componentes.*;

/**
 * Reportes: qué entró, qué salió y por qué en un periodo, con exportación a CSV.
 */
class ReportesPagina implements Pagina {

    private static final int DIAS_POR_DEFECTO = 30;

    private final Contexto contexto;
    private final DatePicker desde = new DatePicker(LocalDate.now().minusDays(DIAS_POR_DEFECTO));
    private final DatePicker hasta = new DatePicker(LocalDate.now());
    private final Label movimientos = new Label("-");
    private final Label entradas = new Label("-");
    private final Label salidas = new Label("-");
    private final Label ajustes = new Label("-");
    private final TableView<LineaMotivo> porMotivo = new TableView<>();
    private final TableView<LineaProducto> masMovidos = new TableView<>();
    private final TableView<LineaProveedor> porProveedor = new TableView<>();
    private final VBox vista;

    ReportesPagina(Contexto contexto) {
        this.contexto = contexto;
        for (DatePicker selector : List.of(desde, hasta)) {
            selector.setConverter(new javafx.util.converter.LocalDateStringConverter(
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"), null));
            selector.setPromptText("dd/mm/aaaa");
        }
        Button consultar = primario("Consultar");
        consultar.setOnAction(e -> recargar());
        Button exportar = new Button("Exportar CSV");
        exportar.setOnAction(e -> exportar());
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox filtros = new HBox(12, campo("Desde", desde), campo("Hasta", hasta), consultar, espacio, exportar);
        filtros.setAlignment(Pos.BOTTOM_LEFT);

        HBox indicadores = new HBox(14,
                kpi("Movimientos", movimientos, "punto-azul"),
                kpi("Unidades que entraron", entradas, "punto-verde"),
                kpi("Unidades que salieron", salidas, "punto-rojo"),
                kpi("Ajustes", ajustes, "punto-ambar"));

        porMotivo.getColumns().setAll(List.of(
                columna("MOTIVO", LineaMotivo::motivo),
                columnaPill("TIPO", LineaMotivo::tipo, ReportesPagina::claseTipo),
                columna("MOV.", LineaMotivo::movimientos),
                columna("UNIDADES", LineaMotivo::unidades)));
        masMovidos.getColumns().setAll(List.of(
                columna("PRODUCTO", LineaProducto::nombre),
                columna("ENTRADAS", LineaProducto::entradas),
                columna("SALIDAS", LineaProducto::salidas)));
        porProveedor.getColumns().setAll(List.of(
                columna("PROVEEDOR", LineaProveedor::proveedor),
                columna("PRODUCTOS", LineaProveedor::productos),
                columna("VALOR (STOCK × COSTO)", (LineaProveedor l) -> Contexto.moneda(l.valor()))));
        anchos(porMotivo, 170, 90, 60, 80);
        anchos(masMovidos, 200, 80, 80);
        anchos(porProveedor, 300, 100, 160);
        for (TableView<?> t : List.of(porMotivo, masMovidos, porProveedor)) {
            t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
            t.setPlaceholder(new Label("Sin movimientos en el periodo"));
            t.setPrefHeight(250);
            t.setMinHeight(200);
        }
        porProveedor.setPrefHeight(190);

        VBox col1 = new VBox(10, titulo("Movimientos por motivo"), porMotivo);
        VBox col2 = new VBox(10, titulo("Productos con más movimiento"), masMovidos);
        VBox col3 = new VBox(10, titulo("Valor del inventario por proveedor"), porProveedor);
        for (VBox c : List.of(col1, col2)) {
            HBox.setHgrow(c, Priority.ALWAYS);
            c.setPrefWidth(400);
        }
        HBox fila = new HBox(16, col1, col2);

        VBox contenido = pagina(encabezado("Reportes", "Qué entró, qué salió y por qué, en el periodo que elijas"),
                filtros, indicadores, fila, col3);
        ScrollPane desplazable = new ScrollPane(contenido);
        desplazable.setFitToWidth(true);
        desplazable.getStyleClass().add("desplazable");
        vista = new VBox(desplazable);
        VBox.setVgrow(desplazable, Priority.ALWAYS);
    }

    private static void anchos(TableView<?> tabla, double... valores) {
        for (int i = 0; i < valores.length; i++) tabla.getColumns().get(i).setPrefWidth(valores[i]);
    }

    private static String claseTipo(String tipo) {
        return switch (tipo) {
            case "ENTRADA" -> "pill-entrada";
            case "SALIDA" -> "pill-salida";
            default -> "pill-ajuste";
        };
    }

    @Override
    public Node vista() {
        return vista;
    }

    @Override
    public void recargar() {
        LocalDate d = desde.getValue();
        LocalDate h = hasta.getValue();
        if (d == null || h == null || d.isAfter(h)) {
            Tareas.mostrarError("El rango de fechas no es válido");
            return;
        }
        Tareas.ejecutar(() -> contexto.api.obtenerReporte(d, h), this::mostrar);
    }

    private void mostrar(ReporteInventario r) {
        movimientos.setText(String.valueOf(r.totalMovimientos()));
        entradas.setText(String.valueOf(r.unidadesEntrada()));
        salidas.setText(String.valueOf(r.unidadesSalida()));
        ajustes.setText(String.valueOf(r.ajustes()));
        porMotivo.setItems(FXCollections.observableArrayList(r.porMotivo()));
        masMovidos.setItems(FXCollections.observableArrayList(r.productosMasMovidos()));
        porProveedor.setItems(FXCollections.observableArrayList(r.valorPorProveedor()));
    }

    private void exportar() {
        LocalDate d = desde.getValue();
        LocalDate h = hasta.getValue();
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar movimientos en CSV");
        selector.setInitialFileName("movimientos_" + d + "_" + h + ".csv");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File archivo = selector.showSaveDialog(vista.getScene().getWindow());
        if (archivo == null) return;
        Tareas.ejecutar(() -> contexto.api.exportarReporteCsv(d, h), csv -> {
            try {
                // BOM para que Excel reconozca las tildes
                Files.writeString(archivo.toPath(), "\uFEFF" + csv, StandardCharsets.UTF_8);
                Tareas.mostrarInfo("Reporte guardado en " + archivo.getAbsolutePath());
            } catch (IOException e) {
                Tareas.mostrarError("No se pudo guardar el archivo: " + e.getMessage());
            }
        });
    }
}
