package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.TipoMovimiento;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

import static com.almastock.escritorio.vista.Componentes.*;

/**
 * Alertas: productos activos en o por debajo de su stock mínimo, o agotados.
 */
class AlertasPagina implements Pagina {

    private final Contexto contexto;
    private final ToggleGroup filtro = new ToggleGroup();
    private final ToggleButton bajo = new ToggleButton("Stock bajo o agotado");
    private final ToggleButton agotados = new ToggleButton("Solo agotados");
    private final TableView<Producto> tabla = new TableView<>();
    private final VBox vista;

    AlertasPagina(Contexto contexto) {
        this.contexto = contexto;
        HBox pestanas = segmentado(filtro, bajo, agotados);
        bajo.setSelected(true);
        filtro.selectedToggleProperty().addListener((o, a, n) -> { if (n != null) recargar(); });

        tabla.getColumns().setAll(List.of(
                columna("CÓDIGO", Producto::getCodigo),
                columna("PRODUCTO", Producto::getNombre),
                columna("PROVEEDOR", Producto::getNombreProveedor),
                columna("STOCK", Producto::getStock),
                columna("MÍNIMO", Producto::getStockMinimo),
                columna("FALTAN", (Producto p) -> Math.max(0, valor(p.getStockMinimo()) - valor(p.getStock()))),
                columnaPill("ESTADO", Producto::getEstado, Componentes::claseEstado)));
        double[] anchos = {100, 220, 220, 70, 70, 70, 110};
        for (int i = 0; i < anchos.length; i++) tabla.getColumns().get(i).setPrefWidth(anchos[i]);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setPlaceholder(new Label("Todo en orden: ningún producto en esta lista"));
        VBox.setVgrow(tabla, Priority.ALWAYS);

        Button entrada = primario("Registrar entrada");
        entrada.setOnAction(e -> {
            Producto p = tabla.getSelectionModel().getSelectedItem();
            if (p == null) {
                Tareas.mostrarError("Seleccione un producto de la tabla");
            } else {
                contexto.abrirMovimientos(p, TipoMovimiento.ENTRADA);
            }
        });
        Label pista = ayuda("Seleccione un producto y registre la entrada de mercancía cuando llegue el pedido.");
        HBox.setHgrow(pista, Priority.ALWAYS);
        HBox acciones = new HBox(10, pista, entrada);
        acciones.setAlignment(Pos.CENTER_LEFT);

        vista = pagina(encabezado("Alertas", "Productos activos que necesitan reposición"), pestanas, tabla, acciones);
    }

    private static int valor(Integer n) {
        return n == null ? 0 : n;
    }

    @Override
    public Node vista() {
        return vista;
    }

    @Override
    public void recargar() {
        Tareas.LlamadaApi<List<Producto>> llamada = agotados.isSelected()
                ? contexto.api::listarSinStock : contexto.api::listarStockBajo;
        Tareas.ejecutar(llamada, lista -> tabla.setItems(FXCollections.observableArrayList(lista)));
    }
}
