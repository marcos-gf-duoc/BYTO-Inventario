package com.byto.ms.inventario.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Clase base de los errores esperados del negocio (herencia).
 *
 * Cada subclase define su propio código HTTP con [estadoHttp] (polimorfismo): el
 * ManejadorErrores no necesita saber qué subclase recibió, solo le pregunta su estado.
 *
 * [codigo] es el campo "codigo" del JSON de error del contrato (docs/arquitectura_API.md),
 * que la app usa para elegir el mensaje que muestra.
 */
public abstract class ErrorNegocio extends RuntimeException {

    private final String codigo;

    protected ErrorNegocio(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }

    public abstract HttpStatus estadoHttp();
}
