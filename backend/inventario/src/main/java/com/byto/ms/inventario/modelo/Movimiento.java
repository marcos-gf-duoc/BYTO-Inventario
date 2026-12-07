package com.byto.ms.inventario.modelo;

import com.byto.ms.inventario.modelo.Enums.TipoMovimiento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tabla "movimientos": el historial de auditoría (Caso §4.1). Solo crece: nunca se edita ni se borra.
 * Guarda el ID anonimizado del operador, nunca un nombre.
 */
@Entity
@Table(name = "movimientos")
public class Movimiento {

    @Id
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMovimiento tipo;

    @Column(nullable = false)
    private String ubicacionId;

    @Column(nullable = false)
    private String codigoInterno;

    private int cantidad;
    private int stockAntes;
    private int stockDespues;

    /** Hora UTC, la asigna el servidor (no el teléfono). */
    @Column(nullable = false)
    private Instant fechaUtc;

    @Column(nullable = false)
    private String operadorId;

    private String motivo;

    @Column(length = 200)
    private String observacion;

    protected Movimiento() {
    }

    public Movimiento(String id, TipoMovimiento tipo, String ubicacionId, String codigoInterno, int cantidad,
                      int stockAntes, int stockDespues, Instant fechaUtc, String operadorId,
                      String motivo, String observacion) {
        this.id = id;
        this.tipo = tipo;
        this.ubicacionId = ubicacionId;
        this.codigoInterno = codigoInterno;
        this.cantidad = cantidad;
        this.stockAntes = stockAntes;
        this.stockDespues = stockDespues;
        this.fechaUtc = fechaUtc;
        this.operadorId = operadorId;
        this.motivo = motivo;
        this.observacion = observacion;
    }

    public String getId() { return id; }
    public TipoMovimiento getTipo() { return tipo; }
    public String getUbicacionId() { return ubicacionId; }
    public String getCodigoInterno() { return codigoInterno; }
    public int getCantidad() { return cantidad; }
    public int getStockAntes() { return stockAntes; }
    public int getStockDespues() { return stockDespues; }
    public Instant getFechaUtc() { return fechaUtc; }
    public String getOperadorId() { return operadorId; }
    public String getMotivo() { return motivo; }
    public String getObservacion() { return observacion; }
}
