package com.byto.inventario.data.remote

import com.byto.inventario.data.model.EstadoAlerta
import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.TipoAlerta
import com.byto.inventario.data.model.TipoMovimiento
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints del microservicio de inventario (puerto 8082). El número es el del contrato.
 * @Path reemplaza {id} en la ruta; @Query agrega "?nombre=valor" (si el valor es null, no se envía).
 */
interface ApiInventario {

    @GET("api/v1/ubicaciones") // 2
    suspend fun ubicaciones(): List<UbicacionDto>

    @PATCH("api/v1/ubicaciones/{id}") // 3
    suspend fun cambiarEstadoUbicacion(@Path("id") id: String, @Body datos: CambioEstadoUbicacionDto): UbicacionDto

    @GET("api/v1/ubicaciones/{id}/existencias") // 4
    suspend fun existencias(
        @Path("id") ubicacionId: String,
        @Query("q") busqueda: String?,
        @Query("estado") estado: EstadoStock?
    ): List<ExistenciaDetalleDto>

    @GET("api/v1/ubicaciones/{id}/existencias/{codigo}") // 5
    suspend fun existencia(@Path("id") ubicacionId: String, @Path("codigo") codigoInterno: String): ExistenciaDetalleDto

    @GET("api/v1/productos/ean/{ean}") // 6
    suspend fun productoPorEan(@Path("ean") ean: String): ProductoDto

    @POST("api/v1/movimientos") // 7
    suspend fun registrarMovimiento(@Body datos: NuevoMovimientoDto): ResultadoMovimientoDto

    @GET("api/v1/movimientos") // 8 (fechas en ISO-8601 UTC)
    suspend fun movimientos(
        @Query("ubicacionId") ubicacionId: String?,
        @Query("usuarioId") usuarioId: String?,
        @Query("tipo") tipo: TipoMovimiento?,
        @Query("desde") desde: String?,
        @Query("hasta") hasta: String?
    ): List<MovimientoDto>

    @GET("api/v1/alertas") // 9
    suspend fun alertas(
        @Query("ubicacionId") ubicacionId: String?,
        @Query("tipo") tipo: TipoAlerta?,
        @Query("estado") estado: EstadoAlerta?
    ): List<AlertaDto>

    @POST("api/v1/alertas/reposicion") // 10
    suspend fun declararReposicion(@Body datos: NuevaReposicionDto): AlertaDto

    @PATCH("api/v1/alertas/{id}") // 11
    suspend fun cambiarEstadoAlerta(@Path("id") id: String, @Body datos: CambioEstadoAlertaDto): AlertaDto

    @GET("api/v1/tablero") // 12
    suspend fun tablero(): TableroDto
}
