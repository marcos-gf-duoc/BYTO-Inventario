package com.byto.inventario.domain

import com.byto.inventario.data.model.Perfil

/**
 * Une la cuenta del servidor con los datos de inventario del teléfono.
 *
 * Por qué hace falta: desde la EFT el backend verifica QUIÉN inicia sesión (correo y
 * contraseña), pero las tiendas y bodegas asignadas a cada persona siguen simuladas en Room
 * con los usuarios de demostración de DatosSinteticos. Según el perfil de la cuenta, se usa
 * la asignación de ubicaciones del usuario de demostración equivalente.
 */
object AsociacionUsuarios {

    /** ID del usuario de demostración cuyas ubicaciones usa una cuenta con este perfil. */
    fun usuarioDemoPara(perfil: Perfil): String = when (perfil) {
        Perfil.OPERADOR -> "OP-001"
        Perfil.ENCARGADO_BODEGA -> "EB-001"
        // El Administrador ve lo mismo que el Gerente (todas las ubicaciones).
        Perfil.GERENTE, Perfil.ADMINISTRADOR -> "GE-001"
    }
}
