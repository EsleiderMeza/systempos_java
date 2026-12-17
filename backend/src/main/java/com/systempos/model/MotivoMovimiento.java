package com.systempos.model;

import java.util.Arrays;
import java.util.List;

/**
 * Motivo de cada movimiento de bodega. Cada motivo pertenece a un solo tipo de movimiento,
 * así los reportes pueden decir por qué entra o sale la mercancía.
 */
public enum MotivoMovimiento {
    COMPRA(TipoMovimiento.ENTRADA, "Compra"),
    DEVOLUCION_CLIENTE(TipoMovimiento.ENTRADA, "Devolución de cliente"),
    OTRA_ENTRADA(TipoMovimiento.ENTRADA, "Otra entrada"),

    VENTA(TipoMovimiento.SALIDA, "Venta"),
    DANO(TipoMovimiento.SALIDA, "Daño"),
    VENCIMIENTO(TipoMovimiento.SALIDA, "Vencimiento"),
    DEVOLUCION_PROVEEDOR(TipoMovimiento.SALIDA, "Devolución a proveedor"),
    USO_INTERNO(TipoMovimiento.SALIDA, "Uso interno"),
    PERDIDA(TipoMovimiento.SALIDA, "Pérdida o robo"),
    OTRA_SALIDA(TipoMovimiento.SALIDA, "Otra salida"),

    CONTEO_FISICO(TipoMovimiento.AJUSTE, "Conteo físico"),
    CORRECCION(TipoMovimiento.AJUSTE, "Corrección");

    private final TipoMovimiento tipo;
    private final String etiqueta;

    MotivoMovimiento(TipoMovimiento tipo, String etiqueta) {
        this.tipo = tipo;
        this.etiqueta = etiqueta;
    }

    public TipoMovimiento getTipo() {
        return tipo;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static List<MotivoMovimiento> delTipo(TipoMovimiento tipo) {
        return Arrays.stream(values()).filter(m -> m.tipo == tipo).toList();
    }

    /** Motivo usado cuando no se indica ninguno. */
    public static MotivoMovimiento porDefecto(TipoMovimiento tipo) {
        return switch (tipo) {
            case ENTRADA -> OTRA_ENTRADA;
            case SALIDA -> OTRA_SALIDA;
            case AJUSTE -> CONTEO_FISICO;
        };
    }
}
