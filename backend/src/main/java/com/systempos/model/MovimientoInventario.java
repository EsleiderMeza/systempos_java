package com.systempos.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Registro histórico (kardex) de cada cambio de stock de un producto.
 */
@Entity
@Table(name = "movimientos_inventario")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimiento tipo;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "stock_anterior", nullable = false)
    private Integer stockAnterior;

    @Column(name = "stock_resultante", nullable = false)
    private Integer stockResultante;

    @Enumerated(EnumType.STRING)
    @Column(name = "motivo_categoria", length = 30)
    private MotivoMovimiento categoria;

    /** Detalle libre (observación) del movimiento. */
    @Column(length = 255)
    private String motivo;

    /** Documento de soporte: número de factura, remisión, acta, etc. */
    @Column(length = 60)
    private String referencia;

    @Column(length = 50)
    private String usuario;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @PrePersist
    protected void onCreate() {
        if (fecha == null) {
            fecha = LocalDateTime.now();
        }
    }

    /** Nombre legible del motivo, para que las apps no tengan que traducir el código. */
    @JsonProperty("motivoEtiqueta")
    public String getMotivoEtiqueta() {
        return categoria == null ? null : categoria.getEtiqueta();
    }
}
