package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.Movimiento;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.TipoMovimiento;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

/**
 * Piezas visuales reutilizables (evita repetir estilos en cada pantalla).
 */
final class Componentes {

    private Componentes() {
    }

    static StackPane marca() {
        Label letra = new Label("A");
        letra.getStyleClass().add("marca-letra");
        StackPane marca = new StackPane(letra);
        marca.getStyleClass().add("marca");
        return marca;
    }

    static VBox campo(String etiqueta, Node control) {
        Label l = new Label(etiqueta);
        l.getStyleClass().add("etiqueta-campo");
        VBox caja = new VBox(4, l, control);
        caja.setPadding(new javafx.geometry.Insets(4, 0, 4, 0));
        return caja;
    }

    static VBox kpi(String titulo, Label valor, String colorPunto) {
        Region punto = new Region();
        punto.getStyleClass().addAll("kpi-punto", colorPunto);
        Label t = new Label(titulo);
        t.getStyleClass().add("kpi-titulo");
        HBox cabecera = new HBox(8, punto, t);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        valor.getStyleClass().add("kpi-valor");
        VBox tarjeta = new VBox(8, cabecera, valor);
        tarjeta.getStyleClass().add("tarjeta");
        tarjeta.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(tarjeta, Priority.ALWAYS);
        return tarjeta;
    }

    static VBox encabezado(String titulo, String subtitulo) {
        Label t = new Label(titulo);
        t.getStyleClass().add("titulo-pagina");
        Label s = new Label(subtitulo);
        s.getStyleClass().add("subtitulo");
        return new VBox(2, t, s);
    }

    static Label pill(String texto, String clase) {
        Label l = new Label(texto);
        l.getStyleClass().addAll("pill", clase);
        return l;
    }

    static String claseEstado(String estado) {
        return switch (estado) {
            case "AGOTADO" -> "pill-agotado";
            case "STOCK BAJO" -> "pill-bajo";
            case "INACTIVO" -> "pill-inactivo";
            default -> "pill-ok";
        };
    }

    static String claseMovimiento(TipoMovimiento tipo) {
        return switch (tipo) {
            case ENTRADA -> "pill-entrada";
            case SALIDA -> "pill-salida";
            case AJUSTE -> "pill-ajuste";
        };
    }

    static <S, T> TableColumn<S, T> columna(String titulo, Function<S, T> valor) {
        TableColumn<S, T> c = new TableColumn<>(titulo);
        c.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(valor.apply(celda.getValue())));
        return c;
    }

    /** Columna que muestra el valor como etiqueta de color. */
    static <S, T> TableColumn<S, T> columnaPill(String titulo, Function<S, T> valor, Function<T, String> clase) {
        TableColumn<S, T> c = columna(titulo, valor);
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean vacio) {
                super.updateItem(item, vacio);
                setText(null);
                setGraphic(vacio || item == null ? null : pill(item.toString(), clase.apply(item)));
            }
        });
        return c;
    }

    static VBox pagina(Node... hijos) {
        VBox v = new VBox(18, hijos);
        v.getStyleClass().add("pagina");
        return v;
    }

    static Label titulo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("titulo-tarjeta");
        return l;
    }

    static Label ayuda(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("subtitulo");
        l.setWrapText(true);
        return l;
    }

    static VBox tarjeta(Node... hijos) {
        VBox v = new VBox(12, hijos);
        v.getStyleClass().add("tarjeta");
        return v;
    }

    static Button primario(String texto) {
        Button b = new Button(texto);
        b.getStyleClass().add("boton-primario");
        return b;
    }

    /** Grupo de botones excluyentes con aspecto de pestañas (siempre queda uno elegido). */
    static HBox segmentado(ToggleGroup grupo, ToggleButton... opciones) {
        for (ToggleButton opcion : opciones) {
            opcion.setToggleGroup(grupo);
            opcion.getStyleClass().add("segmento");
        }
        grupo.selectedToggleProperty().addListener((obs, anterior, nuevo) -> {
            if (nuevo == null && anterior != null) anterior.setSelected(true);
        });
        HBox caja = new HBox(4, opciones);
        caja.getStyleClass().add("segmentado");
        caja.setMaxWidth(Region.USE_PREF_SIZE);
        return caja;
    }

    /** Tabla de productos con las mismas columnas que la web. */
    static void configurarTablaProductos(TableView<Producto> tabla, String vacio) {
        tabla.getColumns().setAll(List.of(
                columna("CÓDIGO", Producto::getCodigo),
                columna("PRODUCTO", Producto::getNombre),
                columna("PROVEEDOR", Producto::getNombreProveedor),
                columna("STOCK", Producto::getStock),
                columna("MÍNIMO", Producto::getStockMinimo),
                columna("COSTO", (Producto p) -> Contexto.moneda(p.getPrecioCompra())),
                columna("PRECIO VENTA", (Producto p) -> Contexto.moneda(p.getPrecioVenta())),
                columnaPill("ESTADO", Producto::getEstado, Componentes::claseEstado)));
        double[] anchos = {90, 200, 190, 65, 70, 100, 110, 120};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumns().get(i).setPrefWidth(anchos[i]);
        }
        tabla.getColumns().get(7).setMinWidth(115);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setPlaceholder(new Label(vacio));
    }

    /** Tabla del kardex con motivo y referencia. */
    static void configurarTablaMovimientos(TableView<Movimiento> tabla, boolean compacta) {
        if (compacta) {
            tabla.getColumns().setAll(List.of(
                    columna("FECHA", (Movimiento m) -> m.fecha() == null ? "" : Contexto.FECHA_CORTA.format(m.fecha())),
                    columna("PRODUCTO", Movimiento::getNombreProducto),
                    columnaPill("TIPO", Movimiento::tipo, Componentes::claseMovimiento),
                    columna("MOTIVO", Movimiento::motivoEtiqueta),
                    columna("CANT.", Movimiento::cantidad)));
            double[] anchos = {125, 160, 100, 120, 55};
            for (int i = 0; i < anchos.length; i++) {
                tabla.getColumns().get(i).setPrefWidth(anchos[i]);
            }
            // Las etiquetas de tipo y la fecha nunca se recortan
            tabla.getColumns().get(0).setMinWidth(122);
            tabla.getColumns().get(2).setMinWidth(95);
        } else {
            tabla.getColumns().setAll(List.of(
                    columna("FECHA", (Movimiento m) -> m.fecha() == null ? "" : Contexto.FECHA.format(m.fecha())),
                    columna("PRODUCTO", Movimiento::getNombreProducto),
                    columnaPill("TIPO", Movimiento::tipo, Componentes::claseMovimiento),
                    columna("MOTIVO", Movimiento::getMotivoCompleto),
                    columna("CANTIDAD", Movimiento::cantidad),
                    columna("STOCK", (Movimiento m) -> m.stockAnterior() + "  →  " + m.stockResultante()),
                    columna("REFERENCIA", (Movimiento m) -> m.referencia() == null ? "—" : m.referencia()),
                    columna("USUARIO", Movimiento::usuario)));
            double[] anchos = {150, 170, 105, 190, 80, 90, 110, 90};
            for (int i = 0; i < anchos.length; i++) {
                tabla.getColumns().get(i).setPrefWidth(anchos[i]);
            }
            tabla.getColumns().get(0).setMinWidth(140);
            tabla.getColumns().get(2).setMinWidth(105);
        }
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setPlaceholder(new Label("Aún no hay movimientos registrados"));
    }
}
