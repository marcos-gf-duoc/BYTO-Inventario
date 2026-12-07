package com.byto.inventario.data.remote

/**
 * Guarda en memoria el token que entrega el backend al iniciar sesión.
 * - Solo en memoria (no en disco): al cerrar la app hay que volver a ingresar, como en E2.
 * - Solo lo leen el repositorio remoto y el interceptor HTTP: los ViewModels y las pantallas
 *   nunca lo ven.
 */
class TokenSesion {

    /** @Volatile: se escribe al iniciar sesión y se lee desde los hilos de red; todos ven el último valor. */
    @Volatile
    var valor: String? = null
}
