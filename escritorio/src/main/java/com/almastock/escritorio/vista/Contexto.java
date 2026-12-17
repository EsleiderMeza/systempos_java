package com.almastock.escritorio.vista;

import com.almastock.escritorio.api.ClienteApi;
import com.almastock.escritorio.modelo.Motivo;
import com.almastock.escritorio.modelo.Producto;
import com.almastock.escritorio.modelo.TipoMovimiento;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Lo que comparten todas las páginas: el cliente de la API, el catálogo de motivos y la navegación.
 */
final class Contexto {

    static final Locale ES_CO = Locale.forLanguageTag("es-CO");
    static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", ES_CO);
    static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd MMM, HH:mm", ES_CO);
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(ES_CO);
    static {
        MONEDA.setMaximumFractionDigits(0);
    }

    final ClienteApi api;
    final String usuario;
    private final List<Motivo> motivos = new ArrayList<>();
    private BiConsumer<Producto, TipoMovimiento> irAMovimientos = (p, t) -> { };

    Contexto(ClienteApi api, String usuario) {
        this.api = api;
        this.usuario = usuario;
    }

    void cargarMotivos(List<Motivo> lista) {
        motivos.clear();
        motivos.addAll(lista);
    }

    List<Motivo> motivosDe(TipoMovimiento tipo) {
        return motivos.stream().filter(m -> m.tipo() == tipo).toList();
    }

    void alNavegarAMovimientos(BiConsumer<Producto, TipoMovimiento> accion) {
        this.irAMovimientos = accion;
    }

    /** Abre la página de movimientos con el kardex del producto y el tipo indicado preseleccionado. */
    void abrirMovimientos(Producto producto, TipoMovimiento tipo) {
        irAMovimientos.accept(producto, tipo);
    }

    static String moneda(BigDecimal valor) {
        return valor == null ? "" : MONEDA.format(valor);
    }
}
