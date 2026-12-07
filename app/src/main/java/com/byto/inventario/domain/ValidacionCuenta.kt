package com.byto.inventario.domain

import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.Perfil

/** Motivos por los que el formulario de una cuenta (P20) no es válido. */
enum class ErrorCuenta {
    /** Un Operador activo debe trabajar en al menos una tienda. */
    TIENDAS_OBLIGATORIAS,

    /** Un Encargado de bodega activo debe tener su bodega. */
    BODEGA_OBLIGATORIA
}

/**
 * Validación pura del formulario de cuentas del Administrador (sin Android).
 * Es la misma regla que aplica el backend (UBICACIONES_OBLIGATORIAS); aquí se revisa antes
 * para mostrar el error junto al campo sin esperar al servidor.
 */
object ValidacionCuenta {

    /**
     * @param estadoDestino cómo quedará la cuenta. Desactivar no exige ubicaciones.
     * @param tiendas tiendas elegidas (Operador).
     * @param bodega bodega elegida (Encargado); null = ninguna.
     */
    fun validar(perfil: Perfil, estadoDestino: EstadoCuenta, tiendas: Set<String>, bodega: String?): ErrorCuenta? {
        if (estadoDestino != EstadoCuenta.ACTIVO) return null
        return when (perfil) {
            Perfil.OPERADOR -> if (tiendas.isEmpty()) ErrorCuenta.TIENDAS_OBLIGATORIAS else null
            Perfil.ENCARGADO_BODEGA -> if (bodega == null) ErrorCuenta.BODEGA_OBLIGATORIA else null
            // El Gerente ve todo y no lleva ubicaciones; las cuentas de Administrador no se editan.
            Perfil.GERENTE, Perfil.ADMINISTRADOR -> null
        }
    }
}
