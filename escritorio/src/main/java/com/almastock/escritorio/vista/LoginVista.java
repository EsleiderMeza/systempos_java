package com.almastock.escritorio.vista;

import com.almastock.escritorio.api.ApiException;
import com.almastock.escritorio.api.ClienteApi;
import com.almastock.escritorio.api.TransporteHttp;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.function.BiConsumer;

/**
 * Pantalla de inicio de sesión: servidor, usuario y contraseña.
 */
public class LoginVista {

    private static final String SERVIDOR_POR_DEFECTO = "http://localhost:8081";

    private final VBox raiz = new VBox(10);
    private final TextField servidor = new TextField(SERVIDOR_POR_DEFECTO);
    private final TextField usuario = new TextField();
    private final PasswordField clave = new PasswordField();
    private final Button ingresar = new Button("Ingresar");
    private final Label estado = new Label();

    public LoginVista(BiConsumer<ClienteApi, String> alIngresar) {
        Label titulo = new Label("AlmaStock");
        titulo.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");
        Label subtitulo = new Label("Sistema de inventario para almacenes");

        usuario.setPromptText("Usuario");
        clave.setPromptText("Contraseña");
        ingresar.setDefaultButton(true);
        ingresar.setMaxWidth(Double.MAX_VALUE);
        estado.setStyle("-fx-text-fill: #c62828;");
        estado.setWrapText(true);

        ingresar.setOnAction(e -> ingresar(alIngresar));

        raiz.setPadding(new Insets(30));
        raiz.setAlignment(Pos.CENTER);
        raiz.getChildren().addAll(titulo, subtitulo,
                new Label("Servidor"), servidor,
                new Label("Usuario"), usuario,
                new Label("Contraseña"), clave,
                ingresar, estado);
    }

    private void ingresar(BiConsumer<ClienteApi, String> alIngresar) {
        if (usuario.getText().isBlank() || clave.getText().isBlank()) {
            estado.setText("Escriba usuario y contraseña");
            return;
        }
        ingresar.setDisable(true);
        estado.setText("Conectando...");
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
                });
            }
        }, "almastock-login");
        hilo.setDaemon(true);
        hilo.start();
    }

    public VBox getRaiz() {
        return raiz;
    }
}
