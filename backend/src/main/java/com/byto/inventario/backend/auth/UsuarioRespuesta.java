package com.byto.inventario.backend.auth;

import com.byto.inventario.backend.usuario.Rol;
import com.byto.inventario.backend.usuario.Usuario;

/**
 * Datos del usuario que el backend devuelve a la app.
 * No incluye la contraseña ni su hash.
 */
public record UsuarioRespuesta(Long id, String nombre, String correo, Rol rol) {

    public static UsuarioRespuesta desde(Usuario u) {
        return new UsuarioRespuesta(u.getId(), u.getNombre(), u.getCorreo(), u.getRol());
    }
}
