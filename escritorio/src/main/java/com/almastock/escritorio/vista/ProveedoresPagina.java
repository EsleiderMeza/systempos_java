package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.Proveedor;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.almastock.escritorio.vista.Componentes.*;

/**
 * Proveedores: alta, edición y eliminación (solo si no tienen productos).
 */
class ProveedoresPagina implements Pagina {

    private final Contexto contexto;
    private final TextField nombre = new TextField();
    private final TextField documento = new TextField();
    private final TextField telefono = new TextField();
    private final TextField email = new TextField();
    private final TextField direccion = new TextField();
    private final Label tituloFormulario = titulo("Nuevo proveedor");
    private final Button guardar = primario("Agregar");
    private final Button cancelar = new Button("Cancelar");
    private final TableView<Proveedor> tabla = new TableView<>();
    private final Map<Long, Long> productosPorProveedor = new HashMap<>();
    private final VBox vista;
    private Proveedor editando;

    ProveedoresPagina(Contexto contexto) {
        this.contexto = contexto;
        nombre.setPromptText("Distribuidora ABC");
        documento.setPromptText("900123456-7");
        telefono.setPromptText("601 2345678");
        email.setPromptText("pedidos@proveedor.com");
        direccion.setPromptText("Calle 10 # 20-30");
        guardar.setOnAction(e -> guardar());
        cancelar.setOnAction(e -> limpiar());
        cancelar.setVisible(false);
        HBox botones = new HBox(10, cancelar, guardar);
        botones.setAlignment(Pos.CENTER_RIGHT);
        VBox formulario = tarjeta(tituloFormulario,
                campo("Empresa", nombre), campo("NIT", documento), campo("Teléfono", telefono),
                campo("Correo (opcional)", email), campo("Dirección", direccion), botones);
        formulario.setPrefWidth(300);
        formulario.setMinWidth(280);

        tabla.getColumns().setAll(List.of(
                columna("EMPRESA", Proveedor::getNombre),
                columna("NIT", Proveedor::getDocumento),
                columna("TELÉFONO", Proveedor::getTelefono),
                columna("CORREO", Proveedor::getEmail),
                columna("PRODUCTOS", (Proveedor p) -> productosPorProveedor.getOrDefault(p.getId(), 0L))));
        double[] anchos = {220, 120, 115, 190, 100};
        double[] minimos = {150, 115, 110, 120, 95};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumns().get(i).setPrefWidth(anchos[i]);
            tabla.getColumns().get(i).setMinWidth(minimos[i]);
        }
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setPlaceholder(new Label("Aún no hay proveedores"));
        tabla.setRowFactory(t -> {
            TableRow<Proveedor> fila = new TableRow<>();
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !fila.isEmpty()) editar(fila.getItem());
            });
            return fila;
        });
        VBox.setVgrow(tabla, Priority.ALWAYS);

        Button editar = new Button("Editar");
        editar.setOnAction(e -> conSeleccion(this::editar));
        Button eliminar = new Button("Eliminar");
        eliminar.setOnAction(e -> conSeleccion(this::eliminar));
        Label pista = ayuda("Un proveedor con productos asociados no se puede eliminar.");
        HBox.setHgrow(pista, Priority.ALWAYS);
        HBox acciones = new HBox(10, pista, editar, eliminar);
        acciones.setAlignment(Pos.CENTER_LEFT);
        VBox derecha = new VBox(12, tabla, acciones);
        HBox.setHgrow(derecha, Priority.ALWAYS);

        HBox cuerpo = new HBox(18, formulario, derecha);
        VBox.setVgrow(cuerpo, Priority.ALWAYS);
        formulario.setMaxHeight(Region.USE_PREF_SIZE);
        vista = pagina(encabezado("Proveedores", "Quién abastece cada producto de la bodega"), cuerpo);
    }

    @Override
    public Node vista() {
        return vista;
    }

    @Override
    public void recargar() {
        Tareas.ejecutar(() -> contexto.api.listarProductos(null), productos -> {
            productosPorProveedor.clear();
            for (Producto p : productos) {
                if (p.getProveedor() != null) productosPorProveedor.merge(p.getProveedor().getId(), 1L, Long::sum);
            }
            Tareas.ejecutar(contexto.api::listarProveedores,
                    lista -> tabla.setItems(FXCollections.observableArrayList(lista)));
        });
    }

    private void conSeleccion(java.util.function.Consumer<Proveedor> accion) {
        Proveedor p = tabla.getSelectionModel().getSelectedItem();
        if (p == null) {
            Tareas.mostrarError("Seleccione un proveedor de la tabla");
            return;
        }
        accion.accept(p);
    }

    private void editar(Proveedor p) {
        editando = p;
        nombre.setText(p.getNombre());
        documento.setText(p.getDocumento());
        telefono.setText(p.getTelefono());
        email.setText(p.getEmail());
        direccion.setText(p.getDireccion());
        tituloFormulario.setText("Editar proveedor");
        guardar.setText("Guardar cambios");
        cancelar.setVisible(true);
    }

    private void limpiar() {
        editando = null;
        for (TextField campo : List.of(nombre, documento, telefono, email, direccion)) campo.clear();
        tituloFormulario.setText("Nuevo proveedor");
        guardar.setText("Agregar");
        cancelar.setVisible(false);
    }

    private void guardar() {
        if (nombre.getText().isBlank() || documento.getText().isBlank()
                || telefono.getText().isBlank() || direccion.getText().isBlank()) {
            Tareas.mostrarError("Empresa, NIT, teléfono y dirección son obligatorios");
            return;
        }
        Proveedor p = new Proveedor();
        p.setId(editando == null ? null : editando.getId());
        p.setNombre(nombre.getText().trim());
        p.setDocumento(documento.getText().trim());
        p.setTelefono(telefono.getText().trim());
        p.setEmail(email.getText().isBlank() ? null : email.getText().trim());
        p.setDireccion(direccion.getText().trim());
        Tareas.ejecutar(() -> contexto.api.guardarProveedor(p), guardado -> {
            limpiar();
            recargar();
        });
    }

    private void eliminar(Proveedor p) {
        if (!Tareas.confirmar("¿Eliminar " + p.getNombre() + "?", "Esta acción no se puede deshacer.")) return;
        Tareas.ejecutar(() -> {
            contexto.api.eliminarProveedor(p.getId());
            return p;
        }, eliminado -> recargar());
    }
}
