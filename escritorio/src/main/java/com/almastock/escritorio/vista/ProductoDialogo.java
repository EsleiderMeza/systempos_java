package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.Producto;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Formulario para crear un producto nuevo.
 */
class ProductoDialogo {

    private final TextField codigo = new TextField();
    private final TextField nombre = new TextField();
    private final TextField precioCompra = new TextField();
    private final TextField precioVenta = new TextField();
    private final Spinner<Integer> stockMinimo = new Spinner<>(0, 100_000, 5);

    Optional<Producto> mostrar() {
        Dialog<Producto> dialogo = new Dialog<>();
        dialogo.setTitle("Nuevo producto");
        dialogo.setHeaderText(null);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Tareas.aplicarEstilos(dialogo.getDialogPane());

        GridPane grilla = new GridPane();
        grilla.setHgap(14);
        grilla.setVgap(10);
        grilla.addRow(0, new Label("Código"), codigo);
        grilla.addRow(1, new Label("Nombre"), nombre);
        grilla.addRow(2, new Label("Precio compra"), precioCompra);
        grilla.addRow(3, new Label("Precio venta"), precioVenta);
        grilla.addRow(4, new Label("Stock mínimo"), stockMinimo);
        dialogo.getDialogPane().setContent(grilla);

        Button ok = (Button) dialogo.getDialogPane().lookupButton(ButtonType.OK);
        ok.setText("Guardar");
        ok.getStyleClass().add("boton-primario");
        ok.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            String error = validar();
            if (error != null) {
                Tareas.mostrarError(error);
                e.consume();
            }
        });
        dialogo.setResultConverter(boton -> boton == ButtonType.OK ? construir() : null);
        return dialogo.showAndWait();
    }

    private String validar() {
        if (codigo.getText().isBlank() || nombre.getText().isBlank()) {
            return "Código y nombre son obligatorios";
        }
        try {
            if (new BigDecimal(precioCompra.getText().trim()).signum() < 0
                    || new BigDecimal(precioVenta.getText().trim()).signum() < 0) {
                return "Los precios no pueden ser negativos";
            }
        } catch (NumberFormatException e) {
            return "Los precios deben ser números (use punto para decimales)";
        }
        return null;
    }

    private Producto construir() {
        Producto p = new Producto();
        p.setCodigo(codigo.getText().trim());
        p.setNombre(nombre.getText().trim());
        p.setPrecioCompra(new BigDecimal(precioCompra.getText().trim()));
        p.setPrecioVenta(new BigDecimal(precioVenta.getText().trim()));
        p.setStockMinimo(stockMinimo.getValue());
        p.setStock(0);
        p.setActivo(1);
        return p;
    }
}
