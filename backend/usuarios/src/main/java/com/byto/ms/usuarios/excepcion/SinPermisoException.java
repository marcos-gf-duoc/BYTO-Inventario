package com.byto.ms.usuarios.excepcion;

import org.springframework.http.HttpStatus;

/** 403 Se sabe quién llama, pero su perfil o el estado de su cuenta no le permite la acción. */
public class SinPermisoException extends ErrorNegocio {

    public SinPermisoException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    @Override
    public HttpStatus estadoHttp() {
        return HttpStatus.FORBIDDEN;
    }
}
