package com.almastock.escritorio.modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Producto tal como lo devuelve la API.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Producto {
    private Long id;
    private String codigo;
    private String nombre;
    private String descripcion;
    private BigDecimal precioCompra;
    private BigDecimal precioVenta;
    private Integer stock;
    private Integer stockMinimo;
    private Integer activo;
    private Proveedor proveedor;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public BigDecimal getPrecioCompra() { return precioCompra; }
    public void setPrecioCompra(BigDecimal precioCompra) { this.precioCompra = precioCompra; }
    public BigDecimal getPrecioVenta() { return precioVenta; }
    public void setPrecioVenta(BigDecimal precioVenta) { this.precioVenta = precioVenta; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }
    public Integer getActivo() { return activo; }
    public void setActivo(Integer activo) { this.activo = activo; }
    public Proveedor getProveedor() { return proveedor; }
    public void setProveedor(Proveedor proveedor) { this.proveedor = proveedor; }

    public boolean estaActivo() {
        return activo == null || activo != 0;
    }

    public String getNombreProveedor() {
        return proveedor == null ? "—" : proveedor.getNombre();
    }

    public boolean tieneStockBajo() {
        return stock != null && stockMinimo != null && stock <= stockMinimo;
    }

    public String getEstado() {
        if (!estaActivo()) return "INACTIVO";
        if (stock == null || stock == 0) return "AGOTADO";
        return tieneStockBajo() ? "STOCK BAJO" : "OK";
    }

    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }
}
