package com.byto.inventario.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints del microservicio de usuarios (puerto 8081), ver docs/arquitectura_API.md.
 * Retrofit genera la implementación: cada función hace la petición HTTP indicada en su anotación.
 * Son `suspend`: esperan la respuesta sin bloquear la pantalla.
 */
interface ApiUsuarios {

    @POST("api/v1/sesion")
    suspend fun iniciarSesion(@Body datos: SolicitudLoginDto): LoginDto

    /** Response<Unit>: la respuesta 204 no trae cuerpo. */
    @DELETE("api/v1/sesion")
    suspend fun cerrarSesion(): Response<Unit>

    @GET("api/v1/usuarios/operadores")
    suspend fun operadores(): List<String>

    // ---------- Administrador ----------

    /** Sin filtros = todas; estado=PENDIENTE…; solicitudesPin=true = las que pidieron PIN. */
    @GET("api/v1/usuarios")
    suspend fun cuentas(
        @Query("estado") estado: String?,
        @Query("solicitudesPin") solicitudesPin: Boolean?
    ): List<UsuarioDto>

    @GET("api/v1/usuarios/{id}")
    suspend fun cuenta(@Path("id") id: String): UsuarioDto

    @PUT("api/v1/usuarios/{id}")
    suspend fun actualizarCuenta(@Path("id") id: String, @Body datos: ActualizarCuentaDto): UsuarioDto

    @DELETE("api/v1/usuarios/{id}")
    suspend fun rechazarSolicitud(@Path("id") id: String): Response<Unit>

    @POST("api/v1/usuarios/{id}/pin-temporal")
    suspend fun generarPinTemporal(@Path("id") id: String): PinTemporalDto
}
