package com.almastock.escritorio.vista;

import com.almastock.escritorio.api.ApiException;
import javafx.application.Platform;
import javafx.scene.control.Alert;

import java.util.function.Consumer;

/**
 * Ejecuta llamadas a la API fuera del hilo de la interfaz para que la ventana no se congele.
 */
final class Tareas {

    @FunctionalInterface
    interface LlamadaApi<T> {
        T ejecutar() throws ApiException;
    }

    private Tareas() {
    }

    static <T> void ejecutar(LlamadaApi<T> llamada, Consumer<T> alTerminar) {
        Thread hilo = new Thread(() -> {
            try {
                T resultado = llamada.ejecutar();
                Platform.runLater(() -> alTerminar.accept(resultado));
            } catch (ApiException e) {
                Platform.runLater(() -> mostrarError(e.getMessage()));
            }
        }, "almastock-api");
        hilo.setDaemon(true);
        hilo.start();
    }

    static void mostrarError(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, mensaje);
        alerta.setHeaderText("No se pudo completar la operación");
        aplicarEstilos(alerta.getDialogPane());
        alerta.showAndWait();
    }

    static void mostrarInfo(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION, mensaje);
        alerta.setHeaderText(null);
        aplicarEstilos(alerta.getDialogPane());
        alerta.showAndWait();
    }

    static boolean confirmar(String pregunta, String detalle) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, detalle,
                javafx.scene.control.ButtonType.OK, javafx.scene.control.ButtonType.CANCEL);
        alerta.setHeaderText(pregunta);
        aplicarEstilos(alerta.getDialogPane());
        return alerta.showAndWait().filter(b -> b == javafx.scene.control.ButtonType.OK).isPresent();
    }

    static void aplicarEstilos(javafx.scene.control.DialogPane panel) {
        panel.getStylesheets().add(
                com.almastock.escritorio.AlmaStockApp.class.getResource("estilos.css").toExternalForm());
    }
}
