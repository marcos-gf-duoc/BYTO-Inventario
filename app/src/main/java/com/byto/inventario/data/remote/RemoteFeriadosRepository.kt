package com.byto.inventario.data.remote

import com.byto.inventario.data.local.FeriadoDao
import com.byto.inventario.data.local.FeriadoEntity
import com.byto.inventario.data.model.Feriado
import com.byto.inventario.data.model.ProximoFeriado
import com.byto.inventario.data.repository.ErrorByto
import com.byto.inventario.data.repository.FeriadosRepository
import com.byto.inventario.domain.Feriados
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Feriados desde la API externa, con respaldo en Room:
 * 1. Pide los feriados del año; si ya no queda ninguno (fines de diciembre), los del siguiente.
 * 2. Guarda la respuesta en la tabla "feriados".
 * 3. Si la API no responde, usa el último dato guardado (marcado como "desde copia").
 *
 * Usa la lógica pura de [Feriados] para elegir el próximo y contar los días.
 */
class RemoteFeriadosRepository(
    private val api: ApiFeriados,
    private val copia: FeriadoDao
) : FeriadosRepository {

    private val errores = TraductorErrores()

    override suspend fun proximoFeriado(hoy: LocalDate): ProximoFeriado? = try {
        desdeApi(hoy)
    } catch (e: CancellationException) {
        throw e // La pantalla se cerró: no es un error.
    } catch (e: ErrorByto) {
        desdeCopia(hoy) // Sin conexión o respuesta inválida: el último dato guardado.
    }

    private suspend fun desdeApi(hoy: LocalDate): ProximoFeriado? {
        var lista = descargar(hoy.year)
        var proximo = Feriados.proximo(lista, hoy)
        if (proximo == null) {
            lista = descargar(hoy.year + 1)
            proximo = Feriados.proximo(lista, hoy)
        }
        return proximo?.let { ProximoFeriado(it, Feriados.diasHasta(it, hoy), desdeCopia = false) }
    }

    /** Descarga un año, deja solo los nacionales y los guarda como respaldo. */
    private suspend fun descargar(anio: Int): List<Feriado> {
        val lista = errores.llamar { api.feriados(anio) }
            .filter { it.global != false }
            .mapNotNull { it.aModelo() }
        copia.guardar(lista.map { FeriadoEntity(it.fecha.toString(), it.nombre) })
        return lista
    }

    private suspend fun desdeCopia(hoy: LocalDate): ProximoFeriado? =
        copia.proximoDesde(hoy.toString())?.let { guardado ->
            val feriado = Feriado(LocalDate.parse(guardado.fecha), guardado.nombre)
            ProximoFeriado(feriado, Feriados.diasHasta(feriado, hoy), desdeCopia = true)
        }

    /** Un feriado con fecha ilegible se descarta en vez de romper la tarjeta. */
    private fun FeriadoDto.aModelo(): Feriado? = try {
        Feriado(LocalDate.parse(date), localName ?: name ?: "Feriado")
    } catch (e: DateTimeParseException) {
        null
    }
}
