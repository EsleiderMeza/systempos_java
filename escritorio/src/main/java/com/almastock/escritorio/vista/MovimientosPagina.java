package com.almastock.escritorio.vista;

import com.almastock.escritorio.modelo.Motivo;
import com.almastock.escritorio.modelo.Movimiento;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.TipoMovimiento;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.Map;

import static com.almastock.escritorio.vista.Componentes.*;

/**
 * Movimientos: registra entradas, salidas y ajustes con su motivo y muestra el kardex.
 */
class MovimientosPagina implements Pagina {

    private static final Map<TipoMovimiento, String> AYUDAS = Map.of(
            TipoMovimiento.ENTRADA, "La cantidad se suma al stock.",
            TipoMovimiento.SALIDA, "La cantidad se descuenta del stock. No se puede sacar más de lo que hay.",
            TipoMovimiento.AJUSTE, "En un ajuste la cantidad es el nuevo stock total, por ejemplo después de un conteo físico.");

    private final Contexto contexto;
    private final ToggleGroup grupoTipo = new ToggleGroup();
    private final ToggleButton entrada = new ToggleButton("Entrada · llega mercancía");
    private final ToggleButton salida = new ToggleButton("Salida · sale de bodega");
    private final ToggleButton ajuste = new ToggleButton("Ajuste · conteo o corrección");
    private final ComboBox<Producto> producto = new ComboBox<>();
    private final ComboBox<Motivo> motivo = new ComboBox<>();
    private final Spinner<Integer> cantidad = new Spinner<>(0, 1_000_000, 1);
    private final Label etiquetaCantidad = new Label("Cantidad");
    private final TextField referencia = new TextField();
    private final TextField detalle = new TextField();
    private final Label ayudaTipo = ayuda("");
    private final Label tituloTabla = titulo("Últimos movimientos");
    private final TableView<Movimiento> tabla = new TableView<>();
    private final VBox vista;
    private Producto kardexActual;

    MovimientosPagina(Contexto contexto) {
        this.contexto = contexto;
        entrada.setUserData(TipoMovimiento.ENTRADA);
        salida.setUserData(TipoMovimiento.SALIDA);
        ajuste.setUserData(TipoMovimiento.AJUSTE);
        HBox tipos = segmentado(grupoTipo, entrada, salida, ajuste);
        grupoTipo.selectedToggleProperty().addListener((o, a, n) -> { if (n != null) aplicarTipo(); });

        producto.setPromptText("Elija un producto");
        producto.setMaxWidth(Double.MAX_VALUE);
        motivo.setMaxWidth(Double.MAX_VALUE);
        cantidad.setEditable(true);
        cantidad.setMaxWidth(Double.MAX_VALUE);
        referencia.setPromptText("Factura, remisión o acta");
        detalle.setPromptText("Ej.: caja golpeada en el transporte");
        Button registrar = primario("Registrar");
        registrar.setOnAction(e -> registrar());
        registrar.setMaxWidth(Double.MAX_VALUE);

        GridPane formulario = new GridPane();
        formulario.setHgap(12);
        formulario.setVgap(6);
        ColumnConstraints[] cols = {porcentaje(36), porcentaje(24), porcentaje(14), porcentaje(26)};
        formulario.getColumnConstraints().addAll(cols);
        etiquetaCantidad.getStyleClass().add("etiqueta-campo");
        formulario.add(campo("Producto", producto), 0, 0);
        formulario.add(campo("Motivo", motivo), 1, 0);
        VBox celdaCantidad = new VBox(4, etiquetaCantidad, cantidad);
        celdaCantidad.setPadding(new javafx.geometry.Insets(4, 0, 4, 0));
        formulario.add(celdaCantidad, 2, 0);
        formulario.add(campo("Referencia (opcional)", referencia), 3, 0);
        formulario.add(campo("Detalle (opcional)", detalle), 0, 1, 3, 1);
        VBox celdaBoton = new VBox(registrar);
        celdaBoton.setAlignment(Pos.BOTTOM_CENTER);
        celdaBoton.setPadding(new javafx.geometry.Insets(0, 0, 4, 0));
        formulario.add(celdaBoton, 3, 1);

        VBox tarjeta = tarjeta(titulo("Registrar movimiento"), tipos, formulario, ayudaTipo);

        Hyperlink verTodos = new Hyperlink("Ver todos");
        verTodos.setOnAction(e -> {
            kardexActual = null;
            recargar();
        });
        HBox cabecera = new HBox(8, tituloTabla, verTodos);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        configurarTablaMovimientos(tabla, false);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        entrada.setSelected(true);
        vista = pagina(encabezado("Movimientos", "Todo lo que entra y sale de la bodega, con su motivo"),
                tarjeta, cabecera, tabla);
    }

    private static ColumnConstraints porcentaje(double valor) {
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(valor);
        return c;
    }

    @Override
    public Node vista() {
        return vista;
    }

    @Override
    public void recargar() {
        Tareas.ejecutar(contexto.api::listarProductosActivos, lista -> {
            Producto elegido = producto.getValue();
            producto.setItems(FXCollections.observableArrayList(lista));
            if (elegido != null) seleccionarProducto(elegido.getId());
        });
        if (kardexActual == null) {
            tituloTabla.setText("Últimos movimientos");
            Tareas.ejecutar(contexto.api::listarMovimientos,
                    lista -> tabla.setItems(FXCollections.observableArrayList(lista)));
        } else {
            tituloTabla.setText("Kardex de " + kardexActual.getNombre());
            Tareas.ejecutar(() -> contexto.api.obtenerKardex(kardexActual.getId()),
                    lista -> tabla.setItems(FXCollections.observableArrayList(lista)));
        }
    }

    /** Llamado desde otras páginas: muestra el kardex del producto y deja listo el formulario. */
    void prepararPara(Producto p, TipoMovimiento tipo) {
        kardexActual = p;
        if (p != null) producto.setValue(p);
        (tipo == TipoMovimiento.SALIDA ? salida : tipo == TipoMovimiento.AJUSTE ? ajuste : entrada).setSelected(true);
        recargar();
    }

    void motivosCargados() {
        aplicarTipo();
    }

    private void seleccionarProducto(Long id) {
        producto.getItems().stream().filter(x -> x.getId().equals(id)).findFirst().ifPresent(producto::setValue);
    }

    private TipoMovimiento tipoElegido() {
        Toggle t = grupoTipo.getSelectedToggle();
        return t == null ? TipoMovimiento.ENTRADA : (TipoMovimiento) t.getUserData();
    }

    private void aplicarTipo() {
        TipoMovimiento tipo = tipoElegido();
        motivo.setItems(FXCollections.observableArrayList(contexto.motivosDe(tipo)));
        motivo.getSelectionModel().selectFirst();
        etiquetaCantidad.setText(tipo == TipoMovimiento.AJUSTE ? "Nuevo stock total" : "Cantidad");
        ayudaTipo.setText(AYUDAS.get(tipo));
    }

    private void registrar() {
        Producto elegido = producto.getValue();
        if (elegido == null) {
            Tareas.mostrarError("Seleccione un producto");
            return;
        }
        cantidad.increment(0); // confirma lo escrito a mano en el campo
        TipoMovimiento tipo = tipoElegido();
        String codigoMotivo = motivo.getValue() == null ? null : motivo.getValue().codigo();
        Tareas.ejecutar(() -> contexto.api.registrarMovimiento(elegido.getId(), tipo, cantidad.getValue(),
                        codigoMotivo, detalle.getText(), referencia.getText()),
                actualizado -> {
                    detalle.clear();
                    referencia.clear();
                    Tareas.mostrarInfo("Movimiento registrado. Stock actual de "
                            + actualizado.getNombre() + ": " + actualizado.getStock());
                    kardexActual = actualizado;
                    recargar();
                });
    }
}
