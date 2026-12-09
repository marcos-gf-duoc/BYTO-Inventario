package com.byto.inventario.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** RegistroFallasConexion: qué falla queda anotada según el servicio y su respuesta. */
class DiagnosticoConexionTest {

    private val registro = RegistroFallasConexion()

    @Test
    fun sinPeticionesNoHayFalla() {
        assertNull(registro.ultimaFalla)
    }

    @Test
    fun usuariosSinRespuestaQuedaAnotado() {
        registro.registrar(ServicioBackend.USUARIOS, codigoHttp = null)
        assertEquals(FallaConexion.USUARIOS_NO_RESPONDE, registro.ultimaFalla)
    }

    @Test
    fun inventarioSinRespuestaQuedaAnotado() {
        // El caso del instituto: el login (usuarios) responde y después inventario no.
        registro.registrar(ServicioBackend.USUARIOS, 200)
        registro.registrar(ServicioBackend.INVENTARIO, codigoHttp = null)
        assertEquals(FallaConexion.INVENTARIO_NO_RESPONDE, registro.ultimaFalla)
    }

    @Test
    fun inventarioCon503NoAlcanzaAUsuarios() {
        registro.registrar(ServicioBackend.INVENTARIO, 503)
        assertEquals(FallaConexion.INVENTARIO_SIN_USUARIOS, registro.ultimaFalla)
    }

    @Test
    fun cuandoElServicioVuelveAResponderSeBorraSuFalla() {
        registro.registrar(ServicioBackend.INVENTARIO, codigoHttp = null)
        // Un 404 o un 401 también es una respuesta: el servicio está encendido.
        registro.registrar(ServicioBackend.INVENTARIO, 404)
        assertNull(registro.ultimaFalla)
    }

    @Test
    fun laRespuestaDeOtroServicioNoBorraLaFalla() {
        registro.registrar(ServicioBackend.INVENTARIO, codigoHttp = null)
        registro.registrar(ServicioBackend.USUARIOS, 200)
        assertEquals(FallaConexion.INVENTARIO_NO_RESPONDE, registro.ultimaFalla)
    }

    @Test
    fun un503DeUsuariosNoSeConfundeConElDeInventario() {
        // Solo inventario depende de otro servicio; un 503 de usuarios es una respuesta más.
        registro.registrar(ServicioBackend.USUARIOS, codigoHttp = null)
        registro.registrar(ServicioBackend.USUARIOS, 503)
        assertNull(registro.ultimaFalla)
    }
}
