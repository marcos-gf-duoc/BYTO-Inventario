package com.byto.ms.usuarios.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tabla "sesiones": un token por cada inicio de sesión.
 * El token es un texto aleatorio imposible de adivinar; la app lo envía en cada petición
 * (cabecera "Authorization: Bearer ...") para demostrar quién es.
 */
@Entity
@Table(name = "sesiones")
public class Sesion {

    @Id
    private String token;

    @Column(nullable = false)
    private String usuarioId;

    @Column(nullable = false)
    private Instant expiraUtc;

    protected Sesion() {
    }

    public Sesion(String token, String usuarioId, Instant expiraUtc) {
        this.token = token;
        this.usuarioId = usuarioId;
        this.expiraUtc = expiraUtc;
    }

    public String getToken() { return token; }
    public String getUsuarioId() { return usuarioId; }
    public Instant getExpiraUtc() { return expiraUtc; }

    public boolean expiro(Instant ahora) {
        return ahora.isAfter(expiraUtc);
    }
}
