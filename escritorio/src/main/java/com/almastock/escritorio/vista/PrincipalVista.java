package com.almastock.escritorio.vista;

import com.almastock.escritorio.api.ClienteApi;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.*;

import static com.almastock.escritorio.vista.Componentes.marca;

/**
 * Ventana principal: menú lateral con los mismos módulos del sitio web
 * (Inicio, Inventario, Movimientos, Alertas, Proveedores y Reportes).
 */
public class PrincipalVista {

    private final BorderPane raiz = new BorderPane();
    private final StackPane contenido = new StackPane();
    private final ToggleGroup menu = new ToggleGroup();

    private final InicioPagina inicio;
    private final InventarioPagina inventario;
    private final MovimientosPagina movimientos;
    private final AlertasPagina alertas;
    private final ProveedoresPagina proveedores;
    private final ReportesPagina reportes;
    private ToggleButton botonMovimientos;

    public PrincipalVista(ClienteApi api, String usuario, Runnable alSalir) {
        Contexto contexto = new Contexto(api, usuario);
        inicio = new InicioPagina(contexto);
        inventario = new InventarioPagina(contexto);
        movimientos = new MovimientosPagina(contexto);
        alertas = new AlertasPagina(contexto);
        proveedores = new ProveedoresPagina(contexto);
        reportes = new ReportesPagina(contexto);

        raiz.setLeft(crearMenuLateral(usuario, alSalir));
        raiz.setCenter(contenido);

        contexto.alNavegarAMovimientos((producto, tipo) -> {
            botonMovimientos.setSelected(true);
            contenido.getChildren().setAll(movimientos.vista());
            movimientos.prepararPara(producto, tipo);
        });
        Tareas.ejecutar(api::listarMotivos, lista -> {
            contexto.cargarMotivos(lista);
            movimientos.motivosCargados();
        });
        mostrar(inicio);
    }

    public BorderPane getRaiz() {
        return raiz;
    }

    private VBox crearMenuLateral(String usuario, Runnable alSalir) {
        Label nombre = new Label("AlmaStock");
        nombre.getStyleClass().add("nombre-app");
        HBox logo = new HBox(10, marca(), nombre);
        logo.setAlignment(Pos.CENTER_LEFT);
        logo.setPadding(new Insets(0, 6, 10, 6));

        ToggleButton botonInicio = itemMenu("Inicio", Iconos.INICIO, inicio);
        botonMovimientos = itemMenu("Movimientos", Iconos.MOVIMIENTOS, movimientos);
        botonInicio.setSelected(true);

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

        VBox lateral = new VBox(4, logo, botonInicio,
                seccion("INVENTARIO"),
                itemMenu("Inventario", Iconos.INVENTARIO, inventario),
                botonMovimientos,
                itemMenu("Alertas", Iconos.ALERTAS, alertas),
                itemMenu("Proveedores", Iconos.PROVEEDORES, proveedores),
                seccion("ANÁLISIS"),
                itemMenu("Reportes", Iconos.REPORTES, reportes),
                espacio, perfil);
        lateral.getStyleClass().add("menu-lateral");
        return lateral;
    }

    private static Label seccion(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("seccion-menu");
        return l;
    }

    private ToggleButton itemMenu(String texto, String icono, Pagina pagina) {
        ToggleButton boton = new ToggleButton(texto, Iconos.crear(icono));
        boton.setGraphicTextGap(12);
        boton.getStyleClass().add("item-menu");
        boton.setToggleGroup(menu);
        boton.setOnAction(e -> {
            boton.setSelected(true);
            mostrar(pagina);
        });
        return boton;
    }

    /** Cada vez que se entra a una página se recargan sus datos, así siempre muestra lo último. */
    private void mostrar(Pagina pagina) {
        contenido.getChildren().setAll(pagina.vista());
        pagina.recargar();
    }
}
