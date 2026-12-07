package com.byto.ms.usuarios.excepcion;

/** Cuerpo JSON de todo error: { "codigo": "PIN_INCORRECTO", "mensaje": "..." }. */
public record RespuestaError(String codigo, String mensaje) {
}
