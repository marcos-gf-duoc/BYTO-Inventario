package com.byto.inventario.backend.auth;

/** Datos para cambiar la contraseña usando el código recibido. */
public record ConfirmarRecuperacionRequest(String correo, String codigo, String nuevaPassword) {
}
