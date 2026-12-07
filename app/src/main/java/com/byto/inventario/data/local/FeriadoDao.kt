package com.byto.inventario.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert

/**
 * Tabla "feriados": última respuesta de la API externa, para mostrar el próximo feriado sin
 * conexión. No son datos de un usuario: no se borran al cerrar sesión.
 * La fecha se guarda como texto ISO ("2026-12-08"): así ordenar texto es ordenar fechas.
 */
@Entity(tableName = "feriados")
data class FeriadoEntity(
    @PrimaryKey val fecha: String,
    val nombre: String
)

@Dao
interface FeriadoDao {

    @Upsert
    suspend fun guardar(feriados: List<FeriadoEntity>)

    /** El primer feriado guardado desde [desde] (inclusive), o null. */
    @Query("SELECT * FROM feriados WHERE fecha >= :desde ORDER BY fecha LIMIT 1")
    suspend fun proximoDesde(desde: String): FeriadoEntity?
}
