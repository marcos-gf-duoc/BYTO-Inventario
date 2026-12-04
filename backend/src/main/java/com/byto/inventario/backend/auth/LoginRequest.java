package com.byto.inventario.backend.auth;

/** Datos que envía la app al iniciar sesión. */
public record LoginRequest(String correo, String password) {
}
