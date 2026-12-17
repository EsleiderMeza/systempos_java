package com.almastock.escritorio;

import com.almastock.escritorio.api.ClienteApi;
import com.almastock.escritorio.vista.LoginVista;
import com.almastock.escritorio.vista.PrincipalVista;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Aplicación de escritorio de AlmaStock.
 */
public class AlmaStockApp extends Application {

    private Stage ventana;

    @Override
    public void start(Stage ventana) {
        this.ventana = ventana;
        ventana.setTitle("AlmaStock - Escritorio");
        mostrarLogin();
        ventana.show();
    }

    private void mostrarLogin() {
        LoginVista login = new LoginVista(this::mostrarPrincipal);
        ventana.setScene(new Scene(login.getRaiz(), 420, 360));
    }

    private void mostrarPrincipal(ClienteApi api, String usuario) {
        PrincipalVista principal = new PrincipalVista(api, usuario, this::mostrarLogin);
        ventana.setScene(new Scene(principal.getRaiz(), 1100, 680));
        ventana.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
