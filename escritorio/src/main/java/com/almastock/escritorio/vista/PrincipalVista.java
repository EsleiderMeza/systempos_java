package com.almastock.escritorio.vista;

import com.almastock.escritorio.api.ClienteApi;
import com.almastock.escritorio.modelo.Movimiento;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.ResumenInventario;
import com.almastock.escritorio.modelo.TipoMovimiento;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static com.almastock.escritorio.vista.Componentes.*;

/**
 * Ventana principal: menú lateral y tres páginas (inventario, movimientos, alertas).
 */
public class PrincipalVista {

    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO"));
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm",
            Locale.forLanguageTag("es-CO"));

    private final ClienteApi api;
    private final BorderPane raiz = new BorderPane();
    private final StackPane contenido = new StackPane();

    private final Label totalProductos = new Label("-");
    private final Label stockBajo = new Label("-");
    private final Label sinStock = new Label("-");
    private final Label valorCosto = new Label("-");

    private final TextField buscar = new TextField();
    private final TableView<Producto> tablaProductos = new TableView<>();
    private final TableView<Movimiento> tablaMovimientos = new TableView<>();
    private final TableView<Producto> tablaAlertas = new TableView<>();
    private final Label tituloMovimientos = new Label("Últimos movimientos");
    private final ComboBox<Producto> productoMovimiento = new ComboBox<>();

    private final VBox paginaInventario;
    private final VBox paginaMovimientos;
    private final VBox paginaAlertas;
    private final ToggleGroup menu = new ToggleGroup();

    public PrincipalVista(ClienteApi api, String usuario, Runnable alSalir) {
        this.api = api;
        paginaInventario = crearPaginaInventario();
        paginaMovimientos = crearPaginaMovimientos();
        paginaAlertas = crearPaginaAlertas();

        raiz.setLeft(crearMenuLateral(usuario, alSalir));
        raiz.setCenter(contenido);
        mostrar(paginaInventario);
        recargarTodo();
    }

    public BorderPane getRaiz() {
        return raiz;
    }

    // ---------- Menú lateral ----------

    private VBox crearMenuLateral(String usuario, Runnable alSalir) {
        Label nombre = new Label("AlmaStock");
        nombre.getStyleClass().add("nombre-app");
        HBox logo = new HBox(10, marca(), nombre);
        logo.setAlignment(Pos.CENTER_LEFT);
        logo.setPadding(new Insets(0, 6, 10, 6));

        ToggleButton inventario = itemMenu("▦   Inventario", paginaInventario);
        ToggleButton movimientos = itemMenu("⇄   Movimientos", paginaMovimientos);
        ToggleButton alertas = itemMenu("△   Alertas de stock", paginaAlertas);
        inventario.setSelected(true);

        Label seccion = new Label("GESTIÓN");
        seccion.getStyleClass().add("seccion-menu");

        Region espacio = new Region();
        VBox.setVgrow(espacio, Priority.ALWAYS);

        Label letra = new Label(usuario.substring(0, 1).toUpperCase());
        letra.getStyleClass().add("avatar-letra");
        StackPane avatar = new StackPane(letra);
        avatar.getStyleClass().add("avatar");
        Label nombreUsuario = new Label(usuario);
        nombreUsuario.setStyle("-fx-font-weight: bold;");
        Hyperlink salir = new Hyperlink("Cerrar sesión");
        salir.setOnAction(e -> alSalir.run());
        salir.setPadding(Insets.EMPTY);
        HBox perfil = new HBox(10, avatar, new VBox(0, nombreUsuario, salir));
        perfil.setAlignment(Pos.CENTER_LEFT);
        perfil.setPadding(new Insets(10, 6, 0, 6));

        VBox lateral = new VBox(4, logo, seccion, inventario, movimientos, alertas, espacio, perfil);
        lateral.getStyleClass().add("menu-lateral");
        return lateral;
    }

    private ToggleButton itemMenu(String texto, Node pagina) {
        ToggleButton boton = new ToggleButton(texto);
        boton.getStyleClass().add("item-menu");
        boton.setToggleGroup(menu);
        boton.setOnAction(e -> {
            boton.setSelected(true);
            mostrar(pagina);
        });
        return boton;
    }

    private void mostrar(Node pagina) {
        contenido.getChildren().setAll(pagina);
    }

    // ---------- Páginas ----------

    private VBox crearPaginaInventario() {
        HBox indicadores = new HBox(14,
                kpi("Productos", totalProductos, "punto-azul"),
                kpi("Stock bajo", stockBajo, "punto-ambar"),
                kpi("Agotados", sinStock, "punto-rojo"),
                kpi("Valor del inventario", valorCosto, "punto-verde"));

        buscar.setPromptText("Buscar por nombre o código…");
        buscar.setOnAction(e -> cargarProductos());
        HBox.setHgrow(buscar, Priority.ALWAYS);
        Button verKardex = new Button("Ver kardex");
        verKardex.setOnAction(e -> verKardexSeleccionado());
        Button nuevo = new Button("+  Nuevo producto");
        nuevo.getStyleClass().add("boton-primario");
        nuevo.setOnAction(e -> crearProducto());
        HBox barra = new HBox(10, buscar, verKardex, nuevo);
        barra.setAlignment(Pos.CENTER_LEFT);

        configurarTablaProductos(tablaProductos, "No hay productos para mostrar");
        tablaProductos.setRowFactory(t -> {
            TableRow<Producto> fila = new TableRow<>();
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !fila.isEmpty()) verKardex(fila.getItem());
            });
            return fila;
        });
        VBox.setVgrow(tablaProductos, Priority.ALWAYS);

        return pagina(encabezado("Inventario", "Resumen y existencias de todos los productos"),
                indicadores, barra, tablaProductos);
    }

    private VBox crearPaginaMovimientos() {
        productoMovimiento.setPromptText("Producto");
        productoMovimiento.setPrefWidth(260);
        ComboBox<TipoMovimiento> tipo = new ComboBox<>(FXCollections.observableArrayList(TipoMovimiento.values()));
        tipo.getSelectionModel().selectFirst();
        Spinner<Integer> cantidad = new Spinner<>(0, 1_000_000, 1);
        cantidad.setEditable(true);
        cantidad.setPrefWidth(110);
        TextField motivo = new TextField();
        motivo.setPromptText("Compra, merma, devolución…");
        HBox.setHgrow(motivo, Priority.ALWAYS);
        Button guardar = new Button("Registrar");
        guardar.getStyleClass().add("boton-primario");
        guardar.setOnAction(e -> registrarMovimiento(tipo.getValue(), cantidad.getValue(), motivo));

        HBox formulario = new HBox(12,
                campo("Producto", productoMovimiento), campo("Tipo", tipo),
                campo("Cantidad", cantidad), campo("Motivo", motivo));
        HBox.setHgrow(formulario.getChildren().get(3), Priority.ALWAYS);
        HBox filaBoton = new HBox(guardar);
        filaBoton.setAlignment(Pos.CENTER_RIGHT);
        Label ayuda = new Label("En un AJUSTE la cantidad es el nuevo stock total, por ejemplo después de un conteo físico.");
        ayuda.getStyleClass().add("subtitulo");
        VBox tarjeta = new VBox(10, formulario, new HBox(ayuda), filaBoton);
        tarjeta.getStyleClass().add("tarjeta");

        tituloMovimientos.getStyleClass().add("etiqueta-campo");
        Hyperlink verTodos = new Hyperlink("Ver todos");
        verTodos.setOnAction(e -> cargarMovimientos());
        HBox cabeceraTabla = new HBox(8, tituloMovimientos, verTodos);
        cabeceraTabla.setAlignment(Pos.CENTER_LEFT);

        configurarTablaMovimientos();
        VBox.setVgrow(tablaMovimientos, Priority.ALWAYS);
        return pagina(encabezado("Movimientos", "Entradas, salidas y ajustes con su historial (kardex)"),
                tarjeta, cabeceraTabla, tablaMovimientos);
    }

    private VBox crearPaginaAlertas() {
        configurarTablaProductos(tablaAlertas, "Todo en orden: ningún producto está bajo el mínimo");
        VBox.setVgrow(tablaAlertas, Priority.ALWAYS);
        return pagina(encabezado("Alertas de stock", "Productos en o por debajo de su stock mínimo"), tablaAlertas);
    }

    private static VBox pagina(Node... hijos) {
        VBox v = new VBox(18, hijos);
        v.getStyleClass().add("pagina");
        return v;
    }

    // ---------- Tablas ----------

    private void configurarTablaProductos(TableView<Producto> tabla, String vacio) {
        tabla.getColumns().setAll(List.of(
                columna("CÓDIGO", Producto::getCodigo),
                columna("PRODUCTO", Producto::getNombre),
                columna("STOCK", Producto::getStock),
                columna("MÍNIMO", Producto::getStockMinimo),
                columna("PRECIO COMPRA", (Producto p) -> moneda(p.getPrecioCompra())),
                columna("PRECIO VENTA", (Producto p) -> moneda(p.getPrecioVenta())),
                columnaPill("ESTADO", Producto::getEstado, Componentes::claseEstado)));
        double[] anchos = {100, 230, 70, 70, 130, 130, 110};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumns().get(i).setPrefWidth(anchos[i]);
        }
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label(vacio));
    }

    private void configurarTablaMovimientos() {
        tablaMovimientos.getColumns().setAll(List.of(
                columna("FECHA", (Movimiento m) -> m.fecha() == null ? "" : FECHA.format(m.fecha())),
                columna("PRODUCTO", Movimiento::getNombreProducto),
                columnaPill("TIPO", Movimiento::tipo, Componentes::claseMovimiento),
                columna("CANTIDAD", Movimiento::cantidad),
                columna("STOCK", (Movimiento m) -> m.stockAnterior() + "  →  " + m.stockResultante()),
                columna("MOTIVO", Movimiento::motivo),
                columna("USUARIO", Movimiento::usuario)));
        tablaMovimientos.getColumns().get(0).setPrefWidth(150);
        tablaMovimientos.getColumns().get(1).setPrefWidth(200);
        tablaMovimientos.getColumns().get(5).setPrefWidth(200);
        tablaMovimientos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaMovimientos.setPlaceholder(new Label("Aún no hay movimientos registrados"));
    }

    // ---------- Acciones ----------

    private void recargarTodo() {
        Tareas.ejecutar(api::obtenerResumen, this::mostrarResumen);
        cargarProductos();
        cargarMovimientos();
        Tareas.ejecutar(api::listarStockBajo, lista -> tablaAlertas.setItems(FXCollections.observableArrayList(lista)));
    }

    private void mostrarResumen(ResumenInventario r) {
        totalProductos.setText(String.valueOf(r.totalProductos()));
        stockBajo.setText(String.valueOf(r.productosStockBajo()));
        sinStock.setText(String.valueOf(r.productosSinStock()));
        valorCosto.setText(moneda(r.valorCosto()));
    }

    private void cargarProductos() {
        String texto = buscar.getText();
        Tareas.ejecutar(() -> api.listarProductos(texto), lista -> {
            tablaProductos.setItems(FXCollections.observableArrayList(lista));
            if (texto == null || texto.isBlank()) {
                productoMovimiento.setItems(FXCollections.observableArrayList(lista));
            }
        });
    }

    private void cargarMovimientos() {
        tituloMovimientos.setText("Últimos movimientos");
        Tareas.ejecutar(api::listarMovimientos,
                lista -> tablaMovimientos.setItems(FXCollections.observableArrayList(lista)));
    }

    private void registrarMovimiento(TipoMovimiento tipo, int cantidad, TextField motivo) {
        Producto elegido = productoMovimiento.getValue();
        if (elegido == null) {
            Tareas.mostrarError("Seleccione un producto");
            return;
        }
        Tareas.ejecutar(() -> api.registrarMovimiento(elegido.getId(), tipo, cantidad, motivo.getText()),
                actualizado -> {
                    motivo.clear();
                    Tareas.mostrarInfo("Movimiento registrado. Stock actual de "
                            + actualizado.getNombre() + ": " + actualizado.getStock());
                    recargarTodo();
                });
    }

    private void verKardexSeleccionado() {
        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            Tareas.mostrarError("Seleccione un producto de la tabla");
            return;
        }
        verKardex(seleccionado);
    }

    private void verKardex(Producto producto) {
        Tareas.ejecutar(() -> api.obtenerKardex(producto.getId()), lista -> {
            tituloMovimientos.setText("Kardex de " + producto.getNombre());
            tablaMovimientos.setItems(FXCollections.observableArrayList(lista));
            productoMovimiento.getSelectionModel().select(producto);
            menu.getToggles().get(1).setSelected(true);
            mostrar(paginaMovimientos);
        });
    }

    private void crearProducto() {
        new ProductoDialogo().mostrar().ifPresent(nuevo ->
                Tareas.ejecutar(() -> api.crearProducto(nuevo), creado -> {
                    Tareas.mostrarInfo("Producto creado: " + creado.getNombre());
                    recargarTodo();
                }));
    }

    private static String moneda(BigDecimal valor) {
        return valor == null ? "" : MONEDA.format(valor);
    }
}
