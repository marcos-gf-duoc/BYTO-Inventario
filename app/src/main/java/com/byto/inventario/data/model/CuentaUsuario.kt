package com.byto.inventario.data.model

/**
 * Cuenta de usuario guardada en el backend (Supabase). Es distinta de [Usuario]:
 * la cuenta dice QUIÉN inició sesión (lo verifica el servidor); [Usuario] dice en qué
 * ubicaciones trabaja, y esa asignación sigue simulada en el teléfono.
 *
 * Nunca contiene la contraseña: el servidor no la devuelve y la app no la guarda.
 *
 * @param id clave del usuario en la base de datos del backend.
 */
data class CuentaUsuario(
    val id: Long,
    val nombre: String,
    val correo: String,
    val perfil: Perfil
)
