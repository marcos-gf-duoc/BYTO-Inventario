package com.byto.inventario.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea los clientes Retrofit de los microservicios propios.
 *
 * El interceptor agrega "Authorization: Bearer <token>" a cada petición, así no hay que
 * repetirlo en cada endpoint. La API de feriados (externa) usa otro cliente, sin token:
 * el token de BYTO nunca se envía a un servidor ajeno.
 */
class ClientesHttp(
    private val token: TokenSesion,
    urlUsuarios: String,
    urlInventario: String,
    urlFeriados: String
) {

    /** Agrega la cabecera de sesión si hay un token. */
    private val agregarToken = Interceptor { cadena ->
        val actual = token.valor
        val peticion = if (actual == null) {
            cadena.request()
        } else {
            cadena.request().newBuilder().header("Authorization", "Bearer $actual").build()
        }
        cadena.proceed(peticion)
    }

    /**
     * Tiempos de espera cortos: si el backend está apagado, la app lo nota en pocos segundos
     * y muestra "Sin conexión" o los datos guardados, en vez de quedarse cargando.
     */
    private val http = OkHttpClient.Builder()
        .addInterceptor(agregarToken)
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /** Cliente para la API externa: sin el interceptor del token (nunca se envía a un tercero). */
    private val httpExterno = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun retrofit(url: String, cliente: OkHttpClient = http): Retrofit = Retrofit.Builder()
        .baseUrl(url)
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val usuarios: ApiUsuarios = retrofit(urlUsuarios).create(ApiUsuarios::class.java)
    val inventario: ApiInventario = retrofit(urlInventario).create(ApiInventario::class.java)
    val feriados: ApiFeriados = retrofit(urlFeriados, httpExterno).create(ApiFeriados::class.java)
}
