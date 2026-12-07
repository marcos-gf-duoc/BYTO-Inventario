package com.byto.ms.usuarios.dto;

/** Cuerpos JSON de respuesta que no son un usuario. */
public final class Respuestas {

    private Respuestas() {
    }

    /** Inicio de sesión correcto: el token para las siguientes peticiones y los datos del usuario. */
    public record Login(String token, UsuarioDto usuario) {
    }

    /** Se muestra una sola vez al Administrador para que se lo entregue a la persona. */
    public record PinTemporal(String usuarioId, String pinTemporal) {
    }

    public record Mensaje(String mensaje) {
    }
}
