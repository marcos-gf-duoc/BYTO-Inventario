package com.byto.inventario.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST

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
}
