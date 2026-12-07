package com.byto.ms.usuarios.modelo;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Tabla "usuarios". Solo datos ficticios y anonimizados: no hay nombres, RUT ni correos.
 *
 * El PIN nunca se guarda: se guarda su hash BCrypt ([pinHash]). Con el hash se puede
 * comprobar un PIN escrito, pero no se puede obtener el PIN original.
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    /** ID anonimizado, por ejemplo "OP-001". Lo asigna el backend. */
    @Id
    private String id;

    @Column(nullable = false)
    private String etiqueta;

    // EnumType.STRING guarda el nombre ("OPERADOR") y no su posición: así agregar un perfil no rompe los datos.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Perfil perfil;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoUsuario estado;

    @Column(nullable = false)
    private String pinHash;

    /** true después de un PIN temporal: al ingresar debe definir uno nuevo. */
    private boolean debeCambiarPin;

    /** true si pidió recuperar su PIN y el Administrador aún no le genera uno temporal. */
    private boolean solicitaRestablecimiento;

    /** Ubicaciones donde trabaja. @ElementCollection guarda la lista en una tabla aparte. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_ubicaciones", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "ubicacion_id")
    private List<String> ubicacionesIds = new ArrayList<>();

    /** Ubicaciones que solo consulta (caso del Encargado de bodega). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_ubicaciones_consulta", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "ubicacion_id")
    private List<String> ubicacionesConsultaIds = new ArrayList<>();

    @Column(nullable = false)
    private Instant fechaRegistroUtc;

    /** JPA necesita un constructor vacío para crear el objeto al leer la tabla. */
    protected Usuario() {
    }

    public Usuario(String id, String etiqueta, Perfil perfil, EstadoUsuario estado, String pinHash,
                   List<String> ubicacionesIds, List<String> ubicacionesConsultaIds, Instant fechaRegistroUtc) {
        this.id = id;
        this.etiqueta = etiqueta;
        this.perfil = perfil;
        this.estado = estado;
        this.pinHash = pinHash;
        this.ubicacionesIds = new ArrayList<>(ubicacionesIds);
        this.ubicacionesConsultaIds = new ArrayList<>(ubicacionesConsultaIds);
        this.fechaRegistroUtc = fechaRegistroUtc;
    }

    public String getId() { return id; }
    public String getEtiqueta() { return etiqueta; }
    public void setEtiqueta(String etiqueta) { this.etiqueta = etiqueta; }
    public Perfil getPerfil() { return perfil; }
    public EstadoUsuario getEstado() { return estado; }
    public void setEstado(EstadoUsuario estado) { this.estado = estado; }
    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }
    public boolean isDebeCambiarPin() { return debeCambiarPin; }
    public void setDebeCambiarPin(boolean debeCambiarPin) { this.debeCambiarPin = debeCambiarPin; }
    public boolean isSolicitaRestablecimiento() { return solicitaRestablecimiento; }
    public void setSolicitaRestablecimiento(boolean valor) { this.solicitaRestablecimiento = valor; }
    public List<String> getUbicacionesIds() { return ubicacionesIds; }
    public void setUbicacionesIds(List<String> ids) { this.ubicacionesIds = new ArrayList<>(ids); }
    public List<String> getUbicacionesConsultaIds() { return ubicacionesConsultaIds; }
    public void setUbicacionesConsultaIds(List<String> ids) { this.ubicacionesConsultaIds = new ArrayList<>(ids); }
    public Instant getFechaRegistroUtc() { return fechaRegistroUtc; }
}
