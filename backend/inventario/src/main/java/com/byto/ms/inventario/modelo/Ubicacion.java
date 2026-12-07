package com.byto.ms.inventario.modelo;

import com.byto.ms.inventario.modelo.Enums.TipoUbicacion;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla "ubicaciones": Casa Matriz, bodegas y tiendas (docs/decisiones_E1.md, "Estructura"). */
@Entity
@Table(name = "ubicaciones")
public class Ubicacion {

    @Id
    private String id;

    @Column(nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoUbicacion tipo;

    private String dependeDeId;

    private boolean activa;

    /** Posición en la lista original, para devolverlas siempre en el mismo orden. No viaja en el JSON. */
    @JsonIgnore
    private int orden;

    protected Ubicacion() {
    }

    public Ubicacion(String id, String nombre, TipoUbicacion tipo, String dependeDeId, boolean activa, int orden) {
        this.id = id;
        this.nombre = nombre;
        this.tipo = tipo;
        this.dependeDeId = dependeDeId;
        this.activa = activa;
        this.orden = orden;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public TipoUbicacion getTipo() { return tipo; }
    public String getDependeDeId() { return dependeDeId; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public int getOrden() { return orden; }

    /** Casa Matriz no maneja inventario. */
    @JsonIgnore
    public boolean tieneStock() {
        return tipo != TipoUbicacion.ADMINISTRATIVA;
    }
}
