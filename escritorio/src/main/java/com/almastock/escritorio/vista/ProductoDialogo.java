package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.DatosProducto;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.Proveedor;
import javafx.collections.FXCollections;
import javafx.scene.control.*;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Formulario para crear o editar un producto. Al editar, el stock se muestra pero no se cambia:
 * para eso se registra un movimiento.
 */
class ProductoDialogo {

    private static final Proveedor SIN_PROVEEDOR = new Proveedor();
    static {
        SIN_PROVEEDOR.setNombre("Sin proveedor");
    }

    private final Producto original;
    private final TextField codigo = new TextField();
    private final TextField nombre = new TextField();
    private final TextField descripcion = new TextField();
    private final ComboBox<Proveedor> proveedor = new ComboBox<>();
    private final TextField precioCompra = new TextField();
    private final TextField precioVenta = new TextField();
    private final Spinner<Integer> stockMinimo = new Spinner<>(0, 1_000_000, 5);
    private final Spinner<Integer> stockInicial = new Spinner<>(0, 1_000_000, 0);

    ProductoDialogo(Producto original, List<Proveedor> proveedores) {
        this.original = original;
        List<Proveedor> opciones = new ArrayList<>();
        opciones.add(SIN_PROVEEDOR);
        opciones.addAll(proveedores);
        proveedor.setItems(FXCollections.observableArrayList(opciones));
        proveedor.getSelectionModel().selectFirst();
        stockMinimo.setEditable(true);
        stockInicial.setEditable(true);
        if (original != null) {
            codigo.setText(original.getCodigo());
            nombre.setText(original.getNombre());
            descripcion.setText(original.getDescripcion());
            precioCompra.setText(texto(original.getPrecioCompra()));
            precioVenta.setText(texto(original.getPrecioVenta()));
            stockMinimo.getValueFactory().setValue(original.getStockMinimo() == null ? 0 : original.getStockMinimo());
            if (original.getProveedor() != null) {
                opciones.stream().filter(p -> original.getProveedor().getId().equals(p.getId()))
                        .findFirst().ifPresent(proveedor::setValue);
            }
        }
    }

    private static String texto(BigDecimal valor) {
        return valor == null ? "" : valor.stripTrailingZeros().toPlainString();
    }

    Optional<DatosProducto> mostrar() {
        boolean nuevo = original == null;
        Dialog<DatosProducto> dialogo = new Dialog<>();
        dialogo.setTitle(nuevo ? "Nuevo producto" : "Editar producto");
        dialogo.setHeaderText(nuevo ? "Agrega un producto al catálogo de la bodega"
                : "El stock solo cambia con movimientos");
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Tareas.aplicarEstilos(dialogo.getDialogPane());

        GridPane grilla = new GridPane();
        grilla.setHgap(14);
        grilla.setVgap(6);
        ColumnConstraints columna = new ColumnConstraints(240);
        columna.setHgrow(Priority.ALWAYS);
        grilla.getColumnConstraints().addAll(columna, columna);
        grilla.add(Componentes.campo("Código", codigo), 0, 0);
        grilla.add(Componentes.campo("Nombre", nombre), 1, 0);
        grilla.add(Componentes.campo("Descripción (opcional)", descripcion), 0, 1, 2, 1);
        grilla.add(Componentes.campo("Proveedor", proveedor), 0, 2);
        grilla.add(Componentes.campo("Stock mínimo (alerta)", stockMinimo), 1, 2);
        grilla.add(Componentes.campo("Costo unitario", precioCompra), 0, 3);
        grilla.add(Componentes.campo("Precio de venta", precioVenta), 1, 3);
        if (nuevo) {
            grilla.add(Componentes.campo("Stock inicial (entra como compra)", stockInicial), 0, 4);
        } else {
            TextField stock = new TextField(String.valueOf(original.getStock()));
            stock.setDisable(true);
            grilla.add(Componentes.campo("Stock actual", stock), 0, 4);
        }
        for (Control c : List.of(proveedor, stockMinimo, stockInicial)) c.setMaxWidth(Double.MAX_VALUE);
        dialogo.getDialogPane().setContent(grilla);

        Button ok = (Button) dialogo.getDialogPane().lookupButton(ButtonType.OK);
        ok.setText(nuevo ? "Crear producto" : "Guardar cambios");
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

    String validar() {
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

    private DatosProducto construir() {
        Proveedor elegido = proveedor.getValue();
        return new DatosProducto(
                codigo.getText().trim(),
                nombre.getText().trim(),
                descripcion.getText() == null || descripcion.getText().isBlank() ? null : descripcion.getText().trim(),
                new BigDecimal(precioCompra.getText().trim()),
                new BigDecimal(precioVenta.getText().trim()),
                stockMinimo.getValue(),
                elegido == null ? null : elegido.getId(),
                original == null ? stockInicial.getValue() : null);
    }
}
