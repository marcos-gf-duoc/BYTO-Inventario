package com.byto.inventario.backend.usuario;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Usuario del sistema. Se guarda en la tabla "usuarios" de Supabase.
 * La contraseña nunca se guarda en texto plano: solo su hash BCrypt.
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    // El correo es único: se usa para iniciar sesión.
    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    // Hash BCrypt de la contraseña (mide 60 caracteres).
    @Column(nullable = false, length = 100)
    private String passwordHash;

    // Se guarda el nombre del rol (texto) y no su número, para que sea legible en la base.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Rol rol;

    // Código de recuperación de contraseña (6 dígitos). Null si no hay uno pendiente.
    @Column(length = 6)
    private String codigoRecuperacion;

    // Momento en que vence el código. Después de esta hora, ya no sirve.
    private LocalDateTime codigoExpira;

    // Constructor vacío: lo exige JPA.
    public Usuario() {
    }

    public Usuario(String nombre, String correo, String passwordHash, Rol rol) {
        this.nombre = nombre;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.rol = rol;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    public String getCodigoRecuperacion() { return codigoRecuperacion; }
    public void setCodigoRecuperacion(String codigoRecuperacion) { this.codigoRecuperacion = codigoRecuperacion; }

    public LocalDateTime getCodigoExpira() { return codigoExpira; }
    public void setCodigoExpira(LocalDateTime codigoExpira) { this.codigoExpira = codigoExpira; }
}
