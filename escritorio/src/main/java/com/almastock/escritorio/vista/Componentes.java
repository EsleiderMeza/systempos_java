package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.TipoMovimiento;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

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
}
