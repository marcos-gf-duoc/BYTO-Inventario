package com.byto.inventario.data.model

import java.time.LocalDate

/** Un feriado nacional de Chile, según la API externa de feriados (Nager.Date). */
data class Feriado(val fecha: LocalDate, val nombre: String)

/**
 * Lo que muestra la tarjeta "Próximo feriado".
 * @param diasFaltantes 0 = hoy, 1 = mañana…
 * @param desdeCopia true si viene del último dato guardado (la API no respondió).
 */
data class ProximoFeriado(val feriado: Feriado, val diasFaltantes: Long, val desdeCopia: Boolean)
