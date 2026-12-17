package com.almastock.escritorio.vista;

import com.almastock.escritorio.api.ClienteApi;
import com.almastock.escritorio.modelo.Movimiento;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.ResumenInventario;
import com.almastock.escritorio.modelo.TipoMovimiento;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Ventana principal: indicadores, inventario, movimientos y alertas.
 */
public class PrincipalVista {

    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO"));
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ClienteApi api;
    private final BorderPane raiz = new BorderPane();

    private final Label totalProductos = indicador();
    private final Label stockBajo = indicador();
    private final Label sinStock = indicador();
    private final Label valorCosto = indicador();

    private final TextField buscar = new TextField();
    private final TableView<Producto> tablaProductos = new TableView<>();
    private final TableView<Movimiento> tablaMovimientos = new TableView<>();
    private final TableView<Producto> tablaAlertas = new TableView<>();
    private final Label tituloMovimientos = new Label("Últimos movimientos");

    public PrincipalVista(ClienteApi api, String usuario, Runnable alSalir) {
        this.api = api;

        Label titulo = new Label("AlmaStock");
        titulo.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        Button salir = new Button("Cerrar sesión");
        salir.setOnAction(e -> alSalir.run());
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox barra = new HBox(12, titulo, espacio, new Label("Usuario: " + usuario), salir);
        barra.setPadding(new Insets(10, 16, 10, 16));
        barra.setStyle("-fx-background-color: #2c3e50;");
        barra.getChildren().stream().filter(Label.class::isInstance)
                .forEach(n -> n.setStyle(n.getStyle() + "-fx-text-fill: white;"));

        TabPane pestanas = new TabPane(
                new Tab("Inventario", crearPestanaInventario()),
                new Tab("Movimientos", crearPestanaMovimientos()),
                new Tab("Alertas de stock", crearPestanaAlertas()));
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        raiz.setTop(new VBox(barra, crearIndicadores()));
        raiz.setCenter(pestanas);
        recargarTodo();
    }

    public BorderPane getRaiz() {
        return raiz;
    }

    // ---------- Construcción de la interfaz ----------

    private HBox crearIndicadores() {
        HBox fila = new HBox(12,
                tarjeta("Productos", totalProductos),
                tarjeta("Stock bajo", stockBajo),
                tarjeta("Agotados", sinStock),
                tarjeta("Valor del inventario", valorCosto));
        fila.setPadding(new Insets(12, 16, 0, 16));
        return fila;
    }

    private VBox crearPestanaInventario() {
        buscar.setPromptText("Buscar por nombre o código");
        buscar.setOnAction(e -> cargarProductos());
        Button botonBuscar = new Button("Buscar");
        botonBuscar.setOnAction(e -> cargarProductos());
        Button verKardex = new Button("Ver kardex");
        verKardex.setOnAction(e -> verKardexSeleccionado());
        Button nuevo = new Button("Nuevo producto");
        nuevo.setOnAction(e -> crearProducto());
        HBox.setHgrow(buscar, Priority.ALWAYS);

        configurarTablaProductos(tablaProductos);
        VBox.setVgrow(tablaProductos, Priority.ALWAYS);
        return contenedor(new HBox(8, buscar, botonBuscar, verKardex, nuevo), tablaProductos);
    }

    private VBox crearPestanaMovimientos() {
        ComboBox<Producto> producto = new ComboBox<>();
        producto.setPromptText("Producto");
        producto.setOnShowing(e -> producto.setItems(tablaProductos.getItems()));
        ComboBox<TipoMovimiento> tipo = new ComboBox<>(FXCollections.observableArrayList(TipoMovimiento.values()));
        tipo.getSelectionModel().selectFirst();
        Spinner<Integer> cantidad = new Spinner<>(0, 1_000_000, 1);
        cantidad.setEditable(true);
        TextField motivo = new TextField();
        motivo.setPromptText("Motivo (compra, merma, devolución...)");
        HBox.setHgrow(motivo, Priority.ALWAYS);
        Button guardar = new Button("Registrar");
        guardar.setDefaultButton(true);
        guardar.setOnAction(e -> {
            if (producto.getValue() == null) {
                Tareas.mostrarError("Seleccione un producto");
                return;
            }
            Producto elegido = producto.getValue();
            Tareas.ejecutar(() -> api.registrarMovimiento(elegido.getId(), tipo.getValue(),
                            cantidad.getValue(), motivo.getText()),
                    actualizado -> {
                        motivo.clear();
                        Tareas.mostrarInfo("Movimiento registrado. Stock actual de "
                                + actualizado.getNombre() + ": " + actualizado.getStock());
                        recargarTodo();
                    });
        });
        Button verTodos = new Button("Ver últimos movimientos");
        verTodos.setOnAction(e -> cargarMovimientos());

        configurarTablaMovimientos();
        VBox.setVgrow(tablaMovimientos, Priority.ALWAYS);
        tituloMovimientos.setStyle("-fx-font-weight: bold;");
        return contenedor(new HBox(8, producto, tipo, cantidad, motivo, guardar),
                new Label("En un AJUSTE la cantidad es el nuevo stock total (conteo físico)."),
                new HBox(8, tituloMovimientos, verTodos), tablaMovimientos);
    }

    private VBox crearPestanaAlertas() {
        configurarTablaProductos(tablaAlertas);
        VBox.setVgrow(tablaAlertas, Priority.ALWAYS);
        return contenedor(new Label("Productos en o por debajo del stock mínimo"), tablaAlertas);
    }

    private void configurarTablaProductos(TableView<Producto> tabla) {
        tabla.getColumns().setAll(List.of(
                columna("Código", Producto::getCodigo),
                columna("Nombre", Producto::getNombre),
                columna("Stock", Producto::getStock),
                columna("Stock mínimo", Producto::getStockMinimo),
                columna("Precio compra", p -> moneda(p.getPrecioCompra())),
                columna("Precio venta", p -> moneda(p.getPrecioVenta())),
                columna("Estado", Producto::getEstado)));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Producto p, boolean vacio) {
                super.updateItem(p, vacio);
                setStyle(vacio || p == null || "OK".equals(p.getEstado()) ? "" : "-fx-background-color: #fff3e0;");
            }
        });
    }

    private void configurarTablaMovimientos() {
        tablaMovimientos.getColumns().setAll(List.of(
                columna("Fecha", (Movimiento m) -> m.fecha() == null ? "" : FECHA.format(m.fecha())),
                columna("Producto", Movimiento::getNombreProducto),
                columna("Tipo", Movimiento::tipo),
                columna("Cantidad", Movimiento::cantidad),
                columna("Stock anterior", Movimiento::stockAnterior),
                columna("Stock resultante", Movimiento::stockResultante),
                columna("Motivo", Movimiento::motivo),
                columna("Usuario", Movimiento::usuario)));
        tablaMovimientos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    // ---------- Acciones ----------

    private void recargarTodo() {
        cargarResumen();
        cargarProductos();
        cargarMovimientos();
        Tareas.ejecutar(api::listarStockBajo, lista -> tablaAlertas.setItems(FXCollections.observableArrayList(lista)));
    }

    private void cargarResumen() {
        Tareas.ejecutar(api::obtenerResumen, this::mostrarResumen);
    }

    private void mostrarResumen(ResumenInventario r) {
        totalProductos.setText(String.valueOf(r.totalProductos()));
        stockBajo.setText(String.valueOf(r.productosStockBajo()));
        sinStock.setText(String.valueOf(r.productosSinStock()));
        valorCosto.setText(moneda(r.valorCosto()));
    }

    private void cargarProductos() {
        String texto = buscar.getText();
        Tareas.ejecutar(() -> api.listarProductos(texto),
                lista -> tablaProductos.setItems(FXCollections.observableArrayList(lista)));
    }

    private void cargarMovimientos() {
        tituloMovimientos.setText("Últimos movimientos");
        Tareas.ejecutar(api::listarMovimientos,
                lista -> tablaMovimientos.setItems(FXCollections.observableArrayList(lista)));
    }

    private void verKardexSeleccionado() {
        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            Tareas.mostrarError("Seleccione un producto de la tabla");
            return;
        }
        Tareas.ejecutar(() -> api.obtenerKardex(seleccionado.getId()), lista -> {
            tituloMovimientos.setText("Kardex de " + seleccionado.getNombre());
            tablaMovimientos.setItems(FXCollections.observableArrayList(lista));
            ((TabPane) raiz.getCenter()).getSelectionModel().select(1);
        });
    }

    private void crearProducto() {
        new ProductoDialogo().mostrar().ifPresent(nuevo ->
                Tareas.ejecutar(() -> api.crearProducto(nuevo), creado -> {
                    Tareas.mostrarInfo("Producto creado: " + creado.getNombre());
                    recargarTodo();
                }));
    }

    // ---------- Utilidades de presentación ----------

    private static <S, T> TableColumn<S, T> columna(String titulo, Function<S, T> valor) {
        TableColumn<S, T> c = new TableColumn<>(titulo);
        c.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(valor.apply(celda.getValue())));
        return c;
    }

    private static String moneda(java.math.BigDecimal valor) {
        return valor == null ? "" : MONEDA.format(valor);
    }

    private static Label indicador() {
        Label l = new Label("-");
        l.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        return l;
    }

    private static VBox tarjeta(String titulo, Label valor) {
        VBox t = new VBox(4, new Label(titulo), valor);
        t.setPadding(new Insets(10, 16, 10, 16));
        t.setStyle("-fx-background-color: white; -fx-border-color: #dfe6e9; -fx-background-radius: 6; -fx-border-radius: 6;");
        HBox.setHgrow(t, Priority.ALWAYS);
        t.setMaxWidth(Double.MAX_VALUE);
        return t;
    }

    private static VBox contenedor(javafx.scene.Node... hijos) {
        VBox v = new VBox(10, hijos);
        v.setPadding(new Insets(12, 16, 16, 16));
        return v;
    }
}
