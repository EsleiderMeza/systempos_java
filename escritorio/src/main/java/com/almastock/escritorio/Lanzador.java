package com.almastock.escritorio;

/**
 * Punto de entrada del .jar. Se separa de AlmaStockApp para que el jar
 * con JavaFX incluido arranque sin configurar módulos.
 */
public final class Lanzador {
    private Lanzador() {
    }

    public static void main(String[] args) {
        AlmaStockApp.main(args);
    }
}
