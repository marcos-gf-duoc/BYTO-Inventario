package com.byto.inventario.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del backend. @SpringBootApplication activa la configuración automática
 * de Spring y busca las clases (controladores, servicios, repositorios) en este paquete y sus subpaquetes.
 */
@SpringBootApplication
public class BytoBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(BytoBackendApplication.class, args);
    }
}
