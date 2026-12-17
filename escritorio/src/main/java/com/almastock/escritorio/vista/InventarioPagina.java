package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.ResumenInventario;
import com.almastock.escritorio.modelo.TipoMovimiento;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static com.almastock.escritorio.vista.Componentes.*;

/**
 * Inventario: catálogo de productos con su stock. Desde aquí se crean, editan, desactivan
 * y se abre el kardex de cada producto.
 */
class InventarioPagina implements Pagina {

    private final Contexto contexto;
    private final Label productos = new Label("-");
    private final Label stockBajo = new Label("-");
    private final Label agotados = new Label("-");
    private final Label valor = new Label("-");
    private final TextField buscar = new TextField();
    private final TableView<Producto> tabla = new TableView<>();
    private final FilteredList<Producto> filtrados = new FilteredList<>(FXCollections.observableArrayList());
    private final Button estado = new Button("Desactivar");
    private final VBox vista;

    InventarioPagina(Contexto contexto) {
        this.contexto = contexto;
        HBox indicadores = new HBox(14,
                kpi("Productos activos", productos, "punto-azul"),
                kpi("Stock bajo", stockBajo, "punto-ambar"),
                kpi("Agotados", agotados, "punto-rojo"),
                kpi("Valor en bodega (costo)", valor, "punto-verde"));

        buscar.setPromptText("Buscar por nombre, código o proveedor…");
        buscar.textProperty().addListener((o, a, texto) -> filtrar(texto));
        HBox.setHgrow(buscar, Priority.ALWAYS);
        Button movimiento = new Button("Registrar movimiento");
        movimiento.setOnAction(e -> contexto.abrirMovimientos(null, TipoMovimiento.ENTRADA));
        Button nuevo = primario("+  Nuevo producto");
        nuevo.setOnAction(e -> abrirFormulario(null));
        HBox barra = new HBox(10, buscar, movimiento, nuevo);
        barra.setAlignment(Pos.CENTER_LEFT);

        configurarTablaProductos(tabla, "No hay productos para mostrar");
        tabla.setItems(filtrados);
        tabla.setRowFactory(t -> {
            TableRow<Producto> fila = new TableRow<>() {
                @Override
                protected void updateItem(Producto p, boolean vacio) {
                    super.updateItem(p, vacio);
                    getStyleClass().remove("fila-inactiva");
                    if (!vacio && p != null && !p.estaActivo()) getStyleClass().add("fila-inactiva");
                }
            };
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !fila.isEmpty()) {
                    contexto.abrirMovimientos(fila.getItem(), TipoMovimiento.ENTRADA);
                }
            });
            return fila;
        });
        VBox.setVgrow(tabla, Priority.ALWAYS);

        Button kardex = new Button("Ver kardex");
        kardex.setOnAction(e -> conSeleccion(p -> contexto.abrirMovimientos(p, TipoMovimiento.ENTRADA)));
        Button editar = new Button("Editar");
        editar.setOnAction(e -> conSeleccion(this::abrirFormulario));
        estado.setOnAction(e -> conSeleccion(this::cambiarEstado));
        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, p) ->
                estado.setText(p != null && !p.estaActivo() ? "Activar" : "Desactivar"));
        Label pista = ayuda("El stock solo cambia con movimientos. Doble clic en un producto para ver su kardex.");
        HBox.setHgrow(pista, Priority.ALWAYS);
        HBox acciones = new HBox(10, pista, kardex, editar, estado);
        acciones.setAlignment(Pos.CENTER_LEFT);

        vista = pagina(encabezado("Inventario", "Catálogo de productos y existencias en bodega"),
                indicadores, barra, tabla, acciones);
    }

    @Override
    public Node vista() {
        return vista;
    }

    @Override
    public void recargar() {
        Tareas.ejecutar(contexto.api::obtenerResumen, this::mostrarResumen);
        Tareas.ejecutar(() -> contexto.api.listarProductos(null), lista -> {
            List<Producto> ordenados = lista.stream()
                    .sorted(Comparator.comparing((Producto p) -> !p.estaActivo())
                            .thenComparing(p -> p.getNombre() == null ? "" : p.getNombre(), String.CASE_INSENSITIVE_ORDER))
                    .toList();
            ((javafx.collections.ObservableList<Producto>) filtrados.getSource()).setAll(ordenados);
            filtrar(buscar.getText());
        });
    }

    private void filtrar(String texto) {
        String t = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
        filtrados.setPredicate(p -> t.isEmpty()
                || (p.getNombre() + " " + p.getCodigo() + " " + p.getNombreProveedor()).toLowerCase(Locale.ROOT).contains(t));
    }

    private void mostrarResumen(ResumenInventario r) {
        productos.setText(String.valueOf(r.totalProductos()));
        stockBajo.setText(String.valueOf(r.productosStockBajo()));
        agotados.setText(String.valueOf(r.productosSinStock()));
        valor.setText(Contexto.moneda(r.valorCosto()));
    }

    private void conSeleccion(java.util.function.Consumer<Producto> accion) {
        Producto p = tabla.getSelectionModel().getSelectedItem();
        if (p == null) {
            Tareas.mostrarError("Seleccione un producto de la tabla");
            return;
        }
        accion.accept(p);
    }

    private void abrirFormulario(Producto producto) {
        Tareas.ejecutar(contexto.api::listarProveedores, proveedores ->
                new ProductoDialogo(producto, proveedores).mostrar().ifPresent(datos ->
                        Tareas.ejecutar(() -> contexto.api.guardarProducto(
                                        producto == null ? null : producto.getId(), datos),
                                guardado -> {
                                    Tareas.mostrarInfo("Producto guardado: " + guardado.getNombre());
                                    recargar();
                                })));
    }

    private void cambiarEstado(Producto p) {
        boolean activar = !p.estaActivo();
        if (!activar && !Tareas.confirmar("¿Desactivar " + p.getNombre() + "?",
                "Deja de aparecer en movimientos y alertas. Su historial en el kardex se conserva.")) {
            return;
        }
        Tareas.ejecutar(() -> contexto.api.cambiarEstadoProducto(p.getId(), activar), actualizado -> recargar());
    }
}
