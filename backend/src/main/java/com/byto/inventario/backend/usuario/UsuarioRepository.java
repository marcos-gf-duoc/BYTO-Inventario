package com.byto.inventario.backend.usuario;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla de usuarios. Spring implementa los métodos solo,
 * sin que tengamos que escribir SQL.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Sirve para el inicio de sesión y para detectar correos repetidos.
    Optional<Usuario> findByCorreo(String correo);
}
