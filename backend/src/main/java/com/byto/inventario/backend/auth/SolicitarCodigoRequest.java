package com.byto.inventario.backend.auth;

/** Datos para pedir un código de recuperación. */
public record SolicitarCodigoRequest(String correo) {
}
