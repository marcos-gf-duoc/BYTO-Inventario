package com.byto.inventario.backend.auth;

/** Datos que envía la app al registrarse. */
public record RegistroRequest(String nombre, String correo, String password) {
}
