package com.byto.inventario.data.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * Indica si lo que se está mostrando viene de la copia local (sin conexión con el backend).
 * La interfaz lo observa para mostrar el aviso "Datos guardados, sin conexión".
 */
interface OrigenDatos {
    val usandoCopiaLocal: StateFlow<Boolean>
}
