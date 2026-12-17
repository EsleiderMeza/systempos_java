package com.almastock.escritorio.vista;

import javafx.scene.Node;

/**
 * Una sección de la ventana principal (Inicio, Inventario, Movimientos…).
 */
interface Pagina {

    /** Contenido visual de la página. */
    Node vista();

    /** Vuelve a pedir los datos al servidor. */
    void recargar();
}
