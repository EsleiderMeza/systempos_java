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
        // Calendarios y formatos en español de Colombia, sin depender del idioma de Windows
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("es-CO"));
        ventana.setTitle("AlmaStock - Escritorio");
        mostrarLogin();
        ventana.show();
    }

    private void mostrarLogin() {
        LoginVista login = new LoginVista(this::mostrarPrincipal);
        ventana.setScene(conEstilos(new Scene(login.getRaiz(), 960, 640)));
    }

    private void mostrarPrincipal(ClienteApi api, String usuario) {
        PrincipalVista principal = new PrincipalVista(api, usuario, this::mostrarLogin);
        ventana.setScene(conEstilos(new Scene(principal.getRaiz(), 1200, 760)));
        ventana.centerOnScreen();
        ventana.setMaximized(true);
    }

    private static Scene conEstilos(Scene escena) {
        escena.getStylesheets().add(AlmaStockApp.class.getResource("estilos.css").toExternalForm());
        return escena;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
