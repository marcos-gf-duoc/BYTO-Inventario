package com.byto.inventario.domain

import com.byto.inventario.data.model.TipoMovimiento

/**
 * Regla de cada tipo de movimiento (docs/decisiones_E1.md, "Reglas de movimientos").
 * Es la misma idea que ReglaMovimiento del microservicio de inventario.
 *
 * POO:
 * - **Herencia:** Entrada, Salida, Ajuste y Conteo extienden esta clase.
 * - **Polimorfismo:** quien la usa llama a [stockResultante] o [validar] sin saber qué tipo
 *   tiene; cada subclase responde a su manera. Agregar un tipo nuevo es agregar una subclase,
 *   en vez de tocar varios `when` repartidos por el código.
 * - **Método plantilla:** [validar] fija el orden de las revisiones (cantidad → regla propia →
 *   observación) y cada subclase solo aporta lo que la distingue.
 * - `sealed`: el compilador conoce todas las subclases (están en este archivo).
 *   Son `object` porque no guardan datos: basta una única instancia de cada una.
 */
sealed class ReglaMovimiento {

    /** Stock que queda después del movimiento. */
    abstract fun stockResultante(stockActual: Int, cantidad: Int): Int

    /** ¿La cantidad tiene sentido para este tipo? */
    abstract fun cantidadValida(cantidad: Int): Boolean

    /** Revisión propia del tipo, después de la cantidad. Por defecto, ninguna. */
    protected open fun validarPropio(stockActual: Int, cantidad: Int, motivo: String?): ErrorValidacion? = null

    /** Devuelve null si el movimiento es válido, o el primer error encontrado. */
    fun validar(stockActual: Int, cantidad: Int, motivo: String?, observacion: String?): ErrorValidacion? {
        if (!cantidadValida(cantidad)) return ErrorValidacion.CANTIDAD_INVALIDA
        validarPropio(stockActual, cantidad, motivo)?.let { return it }
        if (observacion != null && observacion.length > ReglasInventario.MAX_CARACTERES_OBSERVACION) {
            return ErrorValidacion.OBSERVACION_MUY_LARGA
        }
        return null
    }

    /** Entrada: suma; cantidad > 0. */
    object Entrada : ReglaMovimiento() {
        override fun stockResultante(stockActual: Int, cantidad: Int) = stockActual + cantidad
        override fun cantidadValida(cantidad: Int) = cantidad > 0
    }

    /** Salida: resta; cantidad > 0 y no mayor que el stock. */
    object Salida : ReglaMovimiento() {
        override fun stockResultante(stockActual: Int, cantidad: Int) = stockActual - cantidad
        override fun cantidadValida(cantidad: Int) = cantidad > 0
        override fun validarPropio(stockActual: Int, cantidad: Int, motivo: String?) =
            if (cantidad > stockActual) ErrorValidacion.STOCK_INSUFICIENTE else null
    }

    /** Ajuste: la cantidad trae signo (−2 = restar 2); motivo obligatorio y sin dejar stock negativo. */
    object Ajuste : ReglaMovimiento() {
        override fun stockResultante(stockActual: Int, cantidad: Int) = stockActual + cantidad
        override fun cantidadValida(cantidad: Int) = cantidad != 0
        override fun validarPropio(stockActual: Int, cantidad: Int, motivo: String?): ErrorValidacion? = when {
            // isNullOrBlank: un motivo de puros espacios tampoco sirve.
            motivo.isNullOrBlank() -> ErrorValidacion.MOTIVO_OBLIGATORIO
            stockResultante(stockActual, cantidad) < 0 -> ErrorValidacion.STOCK_NEGATIVO
            else -> null
        }
    }

    /** Conteo: lo contado reemplaza al stock del sistema; cantidad ≥ 0. */
    object Conteo : ReglaMovimiento() {
        override fun stockResultante(stockActual: Int, cantidad: Int) = cantidad
        override fun cantidadValida(cantidad: Int) = cantidad >= 0
    }

    companion object {
        /** Fábrica: el único `when` que queda, para pasar del enum (que viaja en el JSON) a su regla. */
        fun para(tipo: TipoMovimiento): ReglaMovimiento = when (tipo) {
            TipoMovimiento.ENTRADA -> Entrada
            TipoMovimiento.SALIDA -> Salida
            TipoMovimiento.AJUSTE -> Ajuste
            TipoMovimiento.CONTEO -> Conteo
        }
    }
}
