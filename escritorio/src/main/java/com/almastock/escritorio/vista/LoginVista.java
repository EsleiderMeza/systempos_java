package com.almastock.escritorio.vista;

import com.almastock.escritorio.api.ApiException;
import com.almastock.escritorio.api.ClienteApi;
import com.almastock.escritorio.api.TransporteHttp;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.function.BiConsumer;

/**
 * Pantalla de inicio de sesión: servidor, usuario y contraseña.
 */
public class LoginVista {

    private static final String SERVIDOR_POR_DEFECTO = "http://localhost:8081";

    private final StackPane raiz = new StackPane();
    private final TextField servidor = new TextField(SERVIDOR_POR_DEFECTO);
    private final TextField usuario = new TextField();
    private final PasswordField clave = new PasswordField();
    private final Button ingresar = new Button("Ingresar");
    private final Label estado = new Label();

    public LoginVista(BiConsumer<ClienteApi, String> alIngresar) {
        Label titulo = new Label("Bienvenido");
        titulo.getStyleClass().add("titulo-login");
        Label subtitulo = new Label("Ingresa a AlmaStock, el inventario de tu almacén");
        subtitulo.getStyleClass().add("subtitulo");
        subtitulo.setWrapText(true);

        usuario.setPromptText("demo");
        clave.setPromptText("••••••");
        ingresar.setDefaultButton(true);
        ingresar.setMaxWidth(Double.MAX_VALUE);
        ingresar.getStyleClass().add("boton-primario");
        estado.getStyleClass().add("error-texto");
        estado.setWrapText(true);
        ingresar.setOnAction(e -> ingresar(alIngresar));

        VBox tarjeta = new VBox(6,
                Componentes.marca(), espacio(10), titulo, subtitulo, espacio(14),
                Componentes.campo("Usuario", usuario),
                Componentes.campo("Contraseña", clave),
                Componentes.campo("Servidor", servidor),
                espacio(8), ingresar, estado);
        tarjeta.getStyleClass().add("login-tarjeta");
        tarjeta.setMaxWidth(380);
        tarjeta.setMaxHeight(Region.USE_PREF_SIZE);

        raiz.getStyleClass().add("login-fondo");
        raiz.setPadding(new Insets(24));
        raiz.getChildren().add(tarjeta);
        StackPane.setAlignment(tarjeta, Pos.CENTER);
    }

    private void ingresar(BiConsumer<ClienteApi, String> alIngresar) {
        if (usuario.getText().isBlank() || clave.getText().isBlank()) {
            estado.setText("Escriba usuario y contraseña");
            return;
        }
        ingresar.setDisable(true);
        ingresar.setText("Conectando...");
        estado.setText("");
        ClienteApi api = new ClienteApi(servidor.getText().trim(), new TransporteHttp());
        String nombre = usuario.getText().trim();
        String contrasena = clave.getText();

        Thread hilo = new Thread(() -> {
            try {
                api.iniciarSesion(nombre, contrasena);
                Platform.runLater(() -> alIngresar.accept(api, nombre));
            } catch (ApiException ex) {
                Platform.runLater(() -> {
                    estado.setText(ex.getMessage());
                    ingresar.setDisable(false);
                    ingresar.setText("Ingresar");
                });
            }
        }, "almastock-login");
        hilo.setDaemon(true);
        hilo.start();
    }

    private static Region espacio(double alto) {
        Region r = new Region();
        r.setMinHeight(alto);
        return r;
    }

    public StackPane getRaiz() {
        return raiz;
    }
}
