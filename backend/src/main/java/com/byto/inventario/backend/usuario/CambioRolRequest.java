package com.byto.inventario.backend.usuario;

/** Datos para cambiar el rol de un usuario. El rol llega como texto, por ejemplo "GERENTE". */
public record CambioRolRequest(String rol) {
}
