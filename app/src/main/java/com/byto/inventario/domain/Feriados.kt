package com.byto.inventario.domain

import com.byto.inventario.data.model.Feriado
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Reglas puras sobre los feriados (sin Android ni red): se prueban con un test simple.
 * Para BYTO un feriado importa porque antes sube la demanda y no hay despachos: conviene
 * reponer antes (docs/decisiones_ET.md, "API externa").
 */
object Feriados {

    /** Desde cuántos días antes se recomienda planificar la reposición. */
    const val DIAS_AVISO = 7

    /** El primer feriado desde [hoy] (inclusive), o null si no queda ninguno en la lista. */
    fun proximo(feriados: List<Feriado>, hoy: LocalDate): Feriado? =
        feriados.filter { !it.fecha.isBefore(hoy) }.minByOrNull { it.fecha }

    /** Días entre hoy y el feriado: 0 = hoy, 1 = mañana. */
    fun diasHasta(feriado: Feriado, hoy: LocalDate): Long = ChronoUnit.DAYS.between(hoy, feriado.fecha)

    /** ¿Está tan cerca que hay que avisar para reponer? */
    fun esCercano(diasFaltantes: Long): Boolean = diasFaltantes in 0..DIAS_AVISO
}
