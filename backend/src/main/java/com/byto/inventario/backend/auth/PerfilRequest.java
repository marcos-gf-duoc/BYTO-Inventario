package com.byto.inventario.backend.auth;

/**
 * Datos para modificar el perfil. La contraseña actual es obligatoria para cualquier cambio.
 * La nueva contraseña es opcional: si viene vacía, solo se cambia el nombre.
 */
public record PerfilRequest(String nombre, String passwordActual, String nuevaPassword) {
}
