package com.byto.ms.inventario.excepcion;

import org.springframework.http.HttpStatus;

/** 401 No se pudo comprobar quién llama: PIN incorrecto, sin token o sesión vencida. */
public class NoAutenticadoException extends ErrorNegocio {

    public NoAutenticadoException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    @Override
    public HttpStatus estadoHttp() {
        return HttpStatus.UNAUTHORIZED;
    }
}
