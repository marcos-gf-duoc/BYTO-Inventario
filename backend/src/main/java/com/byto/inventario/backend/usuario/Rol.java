package com.byto.inventario.backend.usuario;

/**
 * Roles de usuario del sistema. Cada rol tiene privilegios distintos en la app.
 * Los tres primeros coinciden con los perfiles que ya existen en la app Android.
 */
public enum Rol {
    OPERADOR,
    ENCARGADO_BODEGA,
    GERENTE,
    ADMINISTRADOR
}
