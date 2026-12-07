package com.byto.ms.inventario.excepcion;

import org.springframework.http.HttpStatus;

/** 404 Lo pedido no existe. */
public class NoEncontradoException extends ErrorNegocio {

    public NoEncontradoException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    @Override
    public HttpStatus estadoHttp() {
        return HttpStatus.NOT_FOUND;
    }
}
