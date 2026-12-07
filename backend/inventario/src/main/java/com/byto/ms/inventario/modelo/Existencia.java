package com.byto.ms.inventario.modelo;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/**
 * Tabla "existencias": stock de un producto en una ubicación.
 * Clave compuesta (ubicación + producto): hay una sola fila por producto en cada ubicación.
 */
@Entity
@Table(name = "existencias")
@IdClass(ExistenciaId.class)
public class Existencia {

    @Id
    private String ubicacionId;

    @Id
    private String codigoInterno;

    private int stock;

    /** "Stock mínimo" del Caso §3.2: 10 para todos (umbral global), personalizable a futuro. */
    private int stockMinimo;

    protected Existencia() {
    }

    public Existencia(String ubicacionId, String codigoInterno, int stock, int stockMinimo) {
        this.ubicacionId = ubicacionId;
        this.codigoInterno = codigoInterno;
        this.stock = stock;
        this.stockMinimo = stockMinimo;
    }

    public String getUbicacionId() { return ubicacionId; }
    public String getCodigoInterno() { return codigoInterno; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public int getStockMinimo() { return stockMinimo; }
}
