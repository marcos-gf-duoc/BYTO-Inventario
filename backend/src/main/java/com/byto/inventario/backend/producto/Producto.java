package com.byto.inventario.backend.producto;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Producto del catálogo. Cada fila de la tabla "productos" es un producto.
 * Los nombres de los campos coinciden con el modelo de la app Android (data/model/Producto.kt).
 */
@Entity
@Table(name = "productos")
public class Producto {

    /** Clave técnica que genera la base de datos. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código corto de BYTO, por ejemplo "TE-01". Es único. */
    @Column(nullable = false, unique = true, length = 20)
    private String codigoInterno;

    /** Código de barras de 13 dígitos. Es único. */
    @Column(nullable = false, unique = true, length = 13)
    private String ean13;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 60)
    private String categoria;

    /** JPA necesita un constructor sin parámetros para crear los objetos. */
    public Producto() {
    }

    public Producto(String codigoInterno, String ean13, String nombre, String categoria) {
        this.codigoInterno = codigoInterno;
        this.ean13 = ean13;
        this.nombre = nombre;
        this.categoria = categoria;
    }

    public Long getId() {
        return id;
    }

    public String getCodigoInterno() {
        return codigoInterno;
    }

    public void setCodigoInterno(String codigoInterno) {
        this.codigoInterno = codigoInterno;
    }

    public String getEan13() {
        return ean13;
    }

    public void setEan13(String ean13) {
        this.ean13 = ean13;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }
}
