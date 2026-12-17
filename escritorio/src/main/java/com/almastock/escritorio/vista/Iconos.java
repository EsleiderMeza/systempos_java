package com.almastock.escritorio.vista;

import javafx.scene.shape.SVGPath;

/**
 * Iconos vectoriales del menú (se ven igual en Windows, Linux y macOS, sin depender de fuentes).
 */
final class Iconos {

    static final String INICIO = "M8 1.5 L15 8 H13 V14.5 H9.5 V10 H6.5 V14.5 H3 V8 H1 Z";
    static final String INVENTARIO = "M1.5 1.5h5.5v5.5H1.5z M9 1.5h5.5v5.5H9z M1.5 9h5.5v5.5H1.5z M9 9h5.5v5.5H9z";
    static final String MOVIMIENTOS = "M1 3.5h9.5V1l4.5 4-4.5 4V6.5H1z M15 12.5H5.5V15L1 11l4.5-4v2.5H15z";
    static final String ALERTAS = "M8 1 L15.5 14.5 H0.5 Z M7.1 5.5 V10 H8.9 V5.5 Z M7.1 11.2 V13 H8.9 V11.2 Z";
    static final String PROVEEDORES = "M0.5 3h9.5v8.5H0.5z M11 6h2.6L15.5 8.6V11.5H11z M3.5 14.5a1.6 1.6 0 1 0 0.01 0z M12.5 14.5a1.6 1.6 0 1 0 0.01 0z";
    static final String REPORTES = "M1.5 14.5V8.5h3.2v6z M6.4 14.5V3.5h3.2v11z M11.3 14.5V6h3.2v8.5z";

    private Iconos() {
    }

    static SVGPath crear(String trazo) {
        SVGPath icono = new SVGPath();
        icono.setContent(trazo);
        icono.setFillRule(javafx.scene.shape.FillRule.EVEN_ODD);
        icono.getStyleClass().add("icono-menu");
        return icono;
    }
}
