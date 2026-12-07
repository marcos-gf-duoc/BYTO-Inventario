package com.byto.ms.inventario.excepcion;

import org.springframework.http.HttpStatus;

/** 409 La petición choca con una regla del negocio (por ejemplo, registrar en una ubicación inactiva). */
public class ConflictoException extends ErrorNegocio {

    public ConflictoException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    @Override
    public HttpStatus estadoHttp() {
        return HttpStatus.CONFLICT;
    }
}
