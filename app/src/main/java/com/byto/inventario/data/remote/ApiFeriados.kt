package com.byto.inventario.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

/**
 * API EXTERNA y pública de feriados (Nager.Date, https://date.nager.at), sin clave.
 * A diferencia de ApiUsuarios y ApiInventario (microservicios propios), no es de BYTO:
 * tiene su propio cliente HTTP, sin el token de sesión, y solo HTTPS.
 */
interface ApiFeriados {

    /** GET api/v3/PublicHolidays/2026/CL → feriados de Chile de ese año. */
    @GET("api/v3/PublicHolidays/{anio}/CL")
    suspend fun feriados(@Path("anio") anio: Int): List<FeriadoDto>
}

/**
 * Lo que entrega Nager.Date por cada feriado. [global] = true para los nacionales;
 * false para los regionales (por ejemplo, solo en Arica), que BYTO no considera.
 */
data class FeriadoDto(
    val date: String,
    val localName: String?,
    val name: String?,
    val global: Boolean?
)
