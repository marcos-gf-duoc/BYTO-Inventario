package com.byto.inventario.data.repository

/** Los dos microservicios propios. La API externa de feriados no se vigila: tiene su respaldo en Room. */
enum class ServicioBackend { USUARIOS, INVENTARIO }

/**
 * Por qué se cortó la conexión. P16 lo muestra en texto para diagnosticar rápido
 * (por ejemplo, en un computador nuevo donde falta encender un microservicio).
 */
enum class FallaConexion {
    /** El microservicio de usuarios (8081) no respondió: apagado o puerto no redirigido. */
    USUARIOS_NO_RESPONDE,

    /** El microservicio de inventario (8082) no respondió: apagado o puerto no redirigido. */
    INVENTARIO_NO_RESPONDE,

    /** Inventario respondió 503: está encendido, pero no logra preguntarle a usuarios por el token. */
    INVENTARIO_SIN_USUARIOS
}

/** Lo que necesita leer la pantalla P16: la última falla de conexión, o null si no hubo. */
interface DiagnosticoConexion {
    val ultimaFalla: FallaConexion?
}

/**
 * Guarda la última falla de conexión con el backend. Lo alimenta el cliente HTTP
 * (`VigilanteConexion`, en data/remote) cada vez que un microservicio responde o no responde.
 */
class RegistroFallasConexion : DiagnosticoConexion {

    // @Volatile: las peticiones corren en hilos de OkHttp y la pantalla lee desde el hilo principal.
    @Volatile
    override var ultimaFalla: FallaConexion? = null
        private set

    /**
     * @param servicio a cuál microservicio se le hizo la petición.
     * @param codigoHttp el código de la respuesta, o null si no hubo respuesta (error de red).
     */
    fun registrar(servicio: ServicioBackend, codigoHttp: Int?) {
        ultimaFalla = when {
            codigoHttp == null && servicio == ServicioBackend.USUARIOS -> FallaConexion.USUARIOS_NO_RESPONDE
            codigoHttp == null -> FallaConexion.INVENTARIO_NO_RESPONDE
            codigoHttp == 503 && servicio == ServicioBackend.INVENTARIO -> FallaConexion.INVENTARIO_SIN_USUARIOS
            // El servicio respondió: si la falla guardada era suya, ya se resolvió.
            servicioDe(ultimaFalla) == servicio -> null
            else -> ultimaFalla
        }
    }

    /** A qué microservicio se le hizo la petición que falló. */
    private fun servicioDe(falla: FallaConexion?): ServicioBackend? = when (falla) {
        FallaConexion.USUARIOS_NO_RESPONDE -> ServicioBackend.USUARIOS
        FallaConexion.INVENTARIO_NO_RESPONDE, FallaConexion.INVENTARIO_SIN_USUARIOS -> ServicioBackend.INVENTARIO
        null -> null
    }
}
