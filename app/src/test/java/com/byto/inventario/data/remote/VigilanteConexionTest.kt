package com.byto.inventario.data.remote

import com.byto.inventario.data.repository.FallaConexion
import com.byto.inventario.data.repository.RegistroFallasConexion
import com.byto.inventario.data.repository.ServicioBackend
import io.mockk.every
import io.mockk.mockk
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.net.ConnectException

/** VigilanteConexion: anota la falla y no cambia ni la respuesta ni el error de red. */
class VigilanteConexionTest {

    private val registro = RegistroFallasConexion()
    private val vigilante = VigilanteConexion(ServicioBackend.INVENTARIO, registro)
    private val peticion = Request.Builder().url("http://127.0.0.1:8082/api/v1/productos").build()

    /** Cadena de OkHttp simulada con MockK: devuelve la respuesta indicada al seguir adelante. */
    private fun cadenaQueResponde(codigo: Int): Interceptor.Chain {
        val respuesta = Response.Builder()
            .request(peticion).protocol(Protocol.HTTP_1_1).code(codigo).message("").build()
        return mockk {
            every { request() } returns peticion
            every { proceed(peticion) } returns respuesta
        }
    }

    @Test
    fun anotaElErrorDeRedYLoVuelveALanzar() {
        val cadena: Interceptor.Chain = mockk {
            every { request() } returns peticion
            every { proceed(peticion) } throws ConnectException("Connection refused")
        }
        // El repositorio debe seguir recibiendo la IOException para traducirla a SinConexionException.
        val lanzada = runCatching { vigilante.intercept(cadena) }.exceptionOrNull()
        assertEquals(ConnectException::class.java, lanzada?.javaClass)
        assertEquals(FallaConexion.INVENTARIO_NO_RESPONDE, registro.ultimaFalla)
    }

    @Test
    fun anotaEl503YDevuelveLaMismaRespuesta() {
        val cadena = cadenaQueResponde(503)
        val respuesta = vigilante.intercept(cadena)
        assertEquals(503, respuesta.code)
        assertEquals(FallaConexion.INVENTARIO_SIN_USUARIOS, registro.ultimaFalla)
    }

    @Test
    fun unaRespuestaNormalBorraLaFallaAnterior() {
        registro.registrar(ServicioBackend.INVENTARIO, codigoHttp = null)
        val cadena = cadenaQueResponde(200)
        val respuesta = vigilante.intercept(cadena)
        assertSame(peticion, respuesta.request)
        assertNull(registro.ultimaFalla)
    }
}
