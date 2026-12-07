package com.byto.inventario.data.remote

import android.util.Log
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionInvalidaException
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.data.repository.SinPermisoException
import com.google.gson.Gson
import com.google.gson.JsonParseException
import retrofit2.HttpException
import java.io.IOException
import java.time.format.DateTimeParseException

/**
 * Traduce los errores de red y HTTP a las excepciones de la app. Lo comparten los
 * repositorios remotos de inventario y de cuentas, para no repetir la misma lógica.
 *
 * - IOException (sin red, servidor apagado, tiempo agotado) → SinConexionException (P16).
 * - HttpException (4xx/5xx) → la subclase de ReglaNegocioException que corresponde al "codigo"
 *   del JSON de error. 503 = un microservicio no alcanza a otro: también "sin conexión".
 * - JSON o fecha con formato inesperado → ReglaNegocioException("RESPUESTA_INVALIDA").
 */
class TraductorErrores {

    private val gson = Gson()

    suspend fun <T> llamar(bloque: suspend () -> T): T = try {
        bloque()
    } catch (e: HttpException) {
        throw traducir(e)
    } catch (e: IOException) {
        // Se registra la causa técnica para depurar (no incluye el token ni los datos enviados).
        Log.w(ETIQUETA_LOG, "Sin conexión con el backend: ${e.javaClass.simpleName}: ${e.message}")
        throw SinConexionException()
    } catch (e: JsonParseException) {
        throw ReglaNegocioException("RESPUESTA_INVALIDA", "Respuesta del servidor con formato inesperado.")
    } catch (e: DateTimeParseException) {
        throw ReglaNegocioException("RESPUESTA_INVALIDA", "Fecha del servidor con formato inesperado.")
    }

    /** Lee el JSON { "codigo", "mensaje" } del cuerpo de error. */
    fun traducir(e: HttpException): Exception {
        if (e.code() == 503) return SinConexionException()
        val cuerpo = try {
            e.response()?.errorBody()?.string()
        } catch (io: IOException) {
            null
        }
        val error = try {
            cuerpo?.let { gson.fromJson(it, ErrorDto::class.java) }
        } catch (j: JsonParseException) {
            null
        }
        val codigo = error?.codigo ?: "HTTP_${e.code()}"
        val mensaje = error?.mensaje ?: "El servidor respondió ${e.code()}."
        // Se elige la subclase según el código: así quien la atrapa sabe qué hacer (su "accion").
        // Ojo: PIN_INCORRECTO también es 401, pero es un error del formulario, no una sesión vencida.
        return when (codigo) {
            in CODIGOS_SESION_INVALIDA -> SesionInvalidaException(codigo, mensaje)
            "SIN_PERMISO" -> SinPermisoException(codigo, mensaje)
            else -> ReglaNegocioException(codigo, mensaje)
        }
    }

    private companion object {
        const val ETIQUETA_LOG = "BYTO"

        /** Códigos del backend que significan "la sesión ya no sirve". */
        val CODIGOS_SESION_INVALIDA = setOf("SIN_SESION", "SESION_INVALIDA", "SESION_EXPIRADA")
    }
}
