package com.byto.inventario.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Crea el cliente Retrofit del backend una sola vez (object = una única instancia).
 * AppContainer lo usa para entregar [ApiBackend] a los repositorios remotos.
 */
object ClienteRetrofit {

    /**
     * Dirección del backend de desarrollo.
     * - 10.0.2.2 es, para el emulador de Android, el "localhost" del PC donde corre.
     * - Para un celular físico: cambiarla por la IP local del PC (ver ipconfig), por ejemplo
     *   "http://192.168.1.50:8080/", y agregar esa IP en res/xml/network_security_config.xml.
     * Debe terminar en "/": Retrofit le pega las rutas de ApiBackend.
     */
    const val URL_BASE = "http://10.0.2.2:8080/"

    /** "by lazy": se crea la primera vez que se usa, no al abrir la app. */
    val apiBackend: ApiBackend by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BASE)
            // Gson convierte el JSON de las respuestas en los DTO de DtosBackend.kt, y al revés.
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiBackend::class.java)
    }
}
