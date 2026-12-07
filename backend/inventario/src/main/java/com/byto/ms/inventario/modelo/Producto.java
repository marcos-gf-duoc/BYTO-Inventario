package com.byto.ms.inventario.modelo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla "productos": catálogo de 25 productos sin marcas, con EAN-13 ficticios. */
@Entity
@Table(name = "productos")
public class Producto {

    @Id
    private String codigoInterno;

    /** unique: no puede haber dos productos con el mismo código de barras. */
    @Column(nullable = false, unique = true, length = 13)
    private String ean13;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String categoria;

    @JsonIgnore
    private int orden;

    protected Producto() {
    }

    public Producto(String ean13, String codigoInterno, String nombre, String categoria, int orden) {
        this.ean13 = ean13;
        this.codigoInterno = codigoInterno;
        this.nombre = nombre;
        this.categoria = categoria;
        this.orden = orden;
    }

    public String getEan13() { return ean13; }
    public String getCodigoInterno() { return codigoInterno; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public int getOrden() { return orden; }
}
