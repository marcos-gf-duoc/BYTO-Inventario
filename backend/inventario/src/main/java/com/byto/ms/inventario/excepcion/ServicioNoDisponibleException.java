package com.byto.ms.inventario.excepcion;

import org.springframework.http.HttpStatus;

/** 503: otro microservicio del que dependemos (usuarios) no responde. */
public class ServicioNoDisponibleException extends ErrorNegocio {

    public ServicioNoDisponibleException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    @Override
    public HttpStatus estadoHttp() {
        return HttpStatus.SERVICE_UNAVAILABLE;
    }
}
