package com.byto.ms.inventario.excepcion;

import org.springframework.http.HttpStatus;

/** 400 Datos inválidos: el formato de lo enviado no sirve. */
public class DatosInvalidosException extends ErrorNegocio {

    public DatosInvalidosException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    @Override
    public HttpStatus estadoHttp() {
        return HttpStatus.BAD_REQUEST;
    }
}
