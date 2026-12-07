package com.byto.ms.inventario.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * La hora se pide a un Clock y no directamente a Instant.now(): así las pruebas pueden
 * usar un reloj fijo y comprobar, por ejemplo, que una sesión vence a las 12 horas.
 */
@Configuration
public class ConfiguracionReloj {

    @Bean
    public Clock reloj() {
        return Clock.systemUTC();
    }
}
