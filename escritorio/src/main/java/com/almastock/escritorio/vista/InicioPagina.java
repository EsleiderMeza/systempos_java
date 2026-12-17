package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.Movimiento;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.ResumenInventario;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static com.almastock.escritorio.vista.Componentes.*;

/**
 * Inicio: indicadores del inventario, últimos movimientos y productos que necesitan reposición.
 */
class InicioPagina implements Pagina {

    private static final int ULTIMOS = 8;

    private final Contexto contexto;
    private final Label productos = new Label("-");
    private final Label stockBajo = new Label("-");
    private final Label agotados = new Label("-");
    private final Label valor = new Label("-");
    private final TableView<Movimiento> movimientos = new TableView<>();
    private final TableView<Producto> alertas = new TableView<>();
    private final VBox vista;

    InicioPagina(Contexto contexto) {
        this.contexto = contexto;
        HBox indicadores = new HBox(14,
                kpi("Productos activos", productos, "punto-azul"),
                kpi("Stock bajo", stockBajo, "punto-ambar"),
                kpi("Agotados", agotados, "punto-rojo"),
                kpi("Valor en bodega (costo)", valor, "punto-verde"));

        configurarTablaMovimientos(movimientos, true);
        alertas.getColumns().setAll(List.of(
                columna("PRODUCTO", Producto::getNombre),
                columna("STOCK", Producto::getStock),
                columnaPill("ESTADO", Producto::getEstado, Componentes::claseEstado)));
        double[] anchos = {170, 62, 115};
        for (int i = 0; i < anchos.length; i++) alertas.getColumns().get(i).setPrefWidth(anchos[i]);
        alertas.getColumns().get(1).setMinWidth(62);
        alertas.getColumns().get(2).setMinWidth(115);
        alertas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        alertas.setPlaceholder(new Label("Todo en orden"));
        alertas.setRowFactory(t -> filaQueAbreKardex());

        VBox izquierda = new VBox(10, titulo("Últimos movimientos"), movimientos);
        VBox derecha = new VBox(10, titulo("Necesitan reposición"), alertas);
        VBox.setVgrow(movimientos, Priority.ALWAYS);
        VBox.setVgrow(alertas, Priority.ALWAYS);
        HBox.setHgrow(izquierda, Priority.ALWAYS);
        derecha.setPrefWidth(360);
        derecha.setMinWidth(340);
        HBox columnas = new HBox(18, izquierda, derecha);
        VBox.setVgrow(columnas, Priority.ALWAYS);

        String hoy = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Contexto.ES_CO));
        vista = pagina(encabezado("Hola, " + contexto.usuario, "Así está tu inventario hoy, " + hoy),
                indicadores, columnas);
    }

    private javafx.scene.control.TableRow<Producto> filaQueAbreKardex() {
        javafx.scene.control.TableRow<Producto> fila = new javafx.scene.control.TableRow<>();
        fila.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && !fila.isEmpty()) {
                contexto.abrirMovimientos(fila.getItem(), com.almastock.escritorio.modelo.TipoMovimiento.ENTRADA);
            }
        });
        return fila;
    }

    @Override
    public Node vista() {
        return vista;
    }

    @Override
    public void recargar() {
        Tareas.ejecutar(contexto.api::obtenerResumen, this::mostrarResumen);
        Tareas.ejecutar(contexto.api::listarMovimientos, lista -> movimientos.setItems(
                FXCollections.observableArrayList(lista.stream().limit(ULTIMOS).toList())));
        Tareas.ejecutar(contexto.api::listarStockBajo,
                lista -> alertas.setItems(FXCollections.observableArrayList(lista)));
    }

    private void mostrarResumen(ResumenInventario r) {
        productos.setText(String.valueOf(r.totalProductos()));
        stockBajo.setText(String.valueOf(r.productosStockBajo()));
        agotados.setText(String.valueOf(r.productosSinStock()));
        valor.setText(Contexto.moneda(r.valorCosto()));
    }
}
