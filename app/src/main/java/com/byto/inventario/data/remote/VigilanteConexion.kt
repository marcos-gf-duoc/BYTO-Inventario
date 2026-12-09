package com.byto.inventario.data.remote

import com.byto.inventario.data.repository.RegistroFallasConexion
import com.byto.inventario.data.repository.ServicioBackend
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Interceptor de OkHttp: anota en [registro] si [servicio] respondió o no.
 *
 * Va en el cliente HTTP y no en cada repositorio: así todas las peticiones a un microservicio
 * quedan vigiladas en un solo lugar, sin repetir código. No cambia la petición ni la respuesta,
 * y la excepción de red se vuelve a lanzar para que el repositorio la traduzca como siempre.
 */
class VigilanteConexion(
    private val servicio: ServicioBackend,
    private val registro: RegistroFallasConexion
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val respuesta = try {
            chain.proceed(chain.request())
        } catch (e: IOException) {
            registro.registrar(servicio, codigoHttp = null)
            throw e
        }
        registro.registrar(servicio, respuesta.code)
        return respuesta
    }
}
