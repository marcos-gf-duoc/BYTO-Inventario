package com.byto.ms.usuarios.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;

/**
 * Objetos de seguridad compartidos (Spring los crea una vez y los entrega a quien los pida).
 *
 * BCrypt es el estándar para guardar contraseñas: es lento a propósito y agrega una "sal"
 * aleatoria, así dos PIN iguales tienen hashes distintos y probar millones de PIN cuesta mucho.
 */
@Configuration
public class Seguridad {

    @Bean
    public PasswordEncoder codificadorPin() {
        return new BCryptPasswordEncoder();
    }

    /** Generador de números al azar apto para tokens y PIN temporales (Random común es predecible). */
    @Bean
    public SecureRandom azarSeguro() {
        return new SecureRandom();
    }
}
