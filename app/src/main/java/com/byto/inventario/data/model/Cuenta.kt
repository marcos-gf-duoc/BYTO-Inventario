package com.byto.inventario.data.model

/** Estado de una cuenta en el microservicio de usuarios. */
enum class EstadoCuenta {
    /** Se registró y espera la aprobación del Administrador (no puede ingresar). */
    PENDIENTE,
    ACTIVO,

    /** Desactivada por el Administrador (no puede ingresar; su historial se conserva). */
    INACTIVO
}

/** Filtros de la lista de cuentas (P19). */
enum class FiltroCuentas { PENDIENTES, SOLICITUDES_PIN, ACTIVAS, INACTIVAS, TODAS }

/**
 * Una cuenta vista por el Administrador. A diferencia de [Usuario] (quien inició sesión),
 * incluye el estado y si pidió recuperar su PIN. Nunca incluye el PIN ni su hash.
 *
 * @param debeCambiarPin tiene un PIN temporal: deberá cambiarlo al ingresar.
 * @param solicitaRestablecimiento pidió recuperar su PIN ("¿Olvidaste tu PIN?").
 */
data class Cuenta(
    val id: String,
    val etiqueta: String,
    val perfil: Perfil,
    val estado: EstadoCuenta,
    val ubicacionesIds: List<String>,
    val ubicacionesConsultaIds: List<String>,
    val debeCambiarPin: Boolean,
    val solicitaRestablecimiento: Boolean
)
