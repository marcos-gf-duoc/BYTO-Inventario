package com.byto.inventario.data.repository

import com.byto.inventario.data.model.ProximoFeriado
import java.time.LocalDate

/**
 * API externa de feriados (Nager.Date). Separada del inventario: es otro servicio, ajeno a
 * BYTO, y su falla no debe afectar a los datos propios.
 */
interface FeriadosRepository {
    /**
     * El próximo feriado desde [hoy]. Si la API no responde, el último dato guardado;
     * null si tampoco hay uno guardado. No lanza errores: la tarjeta simplemente no se muestra.
     */
    suspend fun proximoFeriado(hoy: LocalDate): ProximoFeriado?
}
