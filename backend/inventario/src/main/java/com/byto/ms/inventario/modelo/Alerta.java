package com.byto.ms.inventario.modelo;

import com.byto.ms.inventario.modelo.Enums.EstadoAlerta;
import com.byto.ms.inventario.modelo.Enums.EstadoStock;
import com.byto.ms.inventario.modelo.Enums.TipoAlerta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tabla "alertas" (docs/decisiones_E1.md, "Alertas"):
 * - STOCK_BAJO: automática; [nivel] BAJO, CRITICO o SIN_STOCK.
 * - DESCALCE: automática por conteo; [diferencia] = contado − sistema.
 * - REPOSICION: la declara el Encargado ([declaradaPorId]).
 */
@Entity
@Table(name = "alertas")
public class Alerta {

    @Id
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAlerta tipo;

    @Column(nullable = false)
    private String ubicacionId;

    @Column(nullable = false)
    private String codigoInterno;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoAlerta estado;

    @Column(nullable = false)
    private Instant fechaUtc;

    @Enumerated(EnumType.STRING)
    private EstadoStock nivel;

    private Integer diferencia;
    private String movimientoId;
    private String declaradaPorId;

    @Column(length = 200)
    private String observacion;

    protected Alerta() {
    }

    public Alerta(String id, TipoAlerta tipo, String ubicacionId, String codigoInterno, EstadoAlerta estado,
                  Instant fechaUtc, EstadoStock nivel, Integer diferencia, String movimientoId,
                  String declaradaPorId, String observacion) {
        this.id = id;
        this.tipo = tipo;
        this.ubicacionId = ubicacionId;
        this.codigoInterno = codigoInterno;
        this.estado = estado;
        this.fechaUtc = fechaUtc;
        this.nivel = nivel;
        this.diferencia = diferencia;
        this.movimientoId = movimientoId;
        this.declaradaPorId = declaradaPorId;
        this.observacion = observacion;
    }

    public String getId() { return id; }
    public TipoAlerta getTipo() { return tipo; }
    public String getUbicacionId() { return ubicacionId; }
    public String getCodigoInterno() { return codigoInterno; }
    public EstadoAlerta getEstado() { return estado; }
    public void setEstado(EstadoAlerta estado) { this.estado = estado; }
    public Instant getFechaUtc() { return fechaUtc; }
    public EstadoStock getNivel() { return nivel; }
    public void setNivel(EstadoStock nivel) { this.nivel = nivel; }
    public Integer getDiferencia() { return diferencia; }
    public String getMovimientoId() { return movimientoId; }
    public String getDeclaradaPorId() { return declaradaPorId; }
    public String getObservacion() { return observacion; }
}
