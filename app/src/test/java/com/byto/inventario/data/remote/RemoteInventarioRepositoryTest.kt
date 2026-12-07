package com.byto.inventario.data.remote

import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.NuevoMovimiento
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoMovimiento
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Instant

/**
 * Pruebas del repositorio remoto. Las interfaces Retrofit se reemplazan por mocks de MockK:
 * se prueba la traducción (DTO → modelo, errores HTTP → excepciones) sin red ni servidor.
 */
class RemoteInventarioRepositoryTest {

    private val apiUsuarios: ApiUsuarios = mockk()
    private val apiInventario: ApiInventario = mockk()
    private lateinit var token: TokenSesion
    private lateinit var repositorio: RemoteInventarioRepository

    @Before
    fun preparar() {
        token = TokenSesion()
        repositorio = RemoteInventarioRepository(apiUsuarios, apiInventario, token)
    }

    /** Una respuesta de error HTTP con el JSON del contrato. */
    private fun errorHttp(codigoHttp: Int, codigo: String): HttpException =
        HttpException(Response.error<Any>(codigoHttp, """{"codigo":"$codigo","mensaje":"x"}""".toResponseBody()))

    private val usuarioDto = UsuarioDto("OP-001", "Operario", Perfil.OPERADOR, "ACTIVO", listOf("T-ST-1"), null, false, false)

    // ---------- Sesión ----------

    @Test
    fun loginCorrectoGuardaElTokenYDevuelveElUsuario() = runTest {
        coEvery { apiUsuarios.iniciarSesion(SolicitudLoginDto("OP-001", "123456")) } returns LoginDto("tok-123", usuarioDto)

        val usuario = repositorio.autenticar("OP-001", "123456")

        assertEquals("OP-001", usuario.id)
        assertEquals(listOf("T-ST-1"), usuario.ubicacionesIds)
        assertEquals(emptyList<String>(), usuario.ubicacionesConsultaIds)
        assertEquals("tok-123", token.valor)
    }

    @Test
    fun pinIncorrectoSeTraduceConElCodigoDelBackend() = runTest {
        coEvery { apiUsuarios.iniciarSesion(any()) } throws errorHttp(401, "PIN_INCORRECTO")

        val error = assertThrows(ReglaNegocioException::class.java) {
            kotlinx.coroutines.runBlocking { repositorio.autenticar("OP-001", "000000") }
        }

        assertEquals("PIN_INCORRECTO", error.codigo)
        assertNull(token.valor)
    }

    @Test
    fun sinRedEsSinConexion() = runTest {
        coEvery { apiInventario.ubicaciones() } throws IOException("sin red")
        assertThrows(SinConexionException::class.java) {
            kotlinx.coroutines.runBlocking { repositorio.obtenerUbicaciones("OP-001") }
        }
    }

    @Test
    fun error503EsSinConexion() = runTest {
        coEvery { apiInventario.tablero() } throws errorHttp(503, "USUARIOS_NO_DISPONIBLE")
        assertThrows(SinConexionException::class.java) {
            kotlinx.coroutines.runBlocking { repositorio.obtenerTablero() }
        }
    }

    @Test
    fun errorSinCuerpoJsonUsaElCodigoHttp() = runTest {
        coEvery { apiInventario.tablero() } throws HttpException(Response.error<Any>(500, "fallo".toResponseBody()))
        val error = assertThrows(ReglaNegocioException::class.java) {
            kotlinx.coroutines.runBlocking { repositorio.obtenerTablero() }
        }
        assertEquals("HTTP_500", error.codigo)
    }

    @Test
    fun cerrarSesionOlvidaElTokenAunqueNoHayaRed() = runTest {
        token.valor = "tok"
        coEvery { apiUsuarios.cerrarSesion() } throws IOException()

        repositorio.cerrarSesion()

        assertNull(token.valor)
    }

    // ---------- Inventario ----------

    @Test
    fun productoInexistenteEsNullYNoUnError() = runTest {
        coEvery { apiInventario.productoPorEan("2000000000999") } throws errorHttp(404, "NO_ENCONTRADO")
        assertNull(repositorio.buscarProductoPorEan(" 2000000000999 "))
    }

    @Test
    fun existenciasConvierteElDtoYNoEnviaBusquedaVacia() = runTest {
        val dto = ExistenciaDetalleDto(
            ExistenciaDto("T-ST-1", "DE-03", 7, 10),
            ProductoDto("2000000000084", "DE-03", "Mat de yoga", "Deportes"),
            estado = null // si falta, se calcula con la regla del dominio
        )
        coEvery { apiInventario.existencias("T-ST-1", null, null) } returns listOf(dto)

        val lista = repositorio.obtenerExistencias("T-ST-1", busqueda = "  ")

        assertEquals("Mat de yoga", lista.single().producto.nombre)
        assertEquals(EstadoStock.BAJO, lista.single().estado)
    }

    @Test
    fun registrarMovimientoNoEnviaElOperador() = runTest {
        val respuesta = ResultadoMovimientoDto(
            MovimientoDto("MOV-0007", TipoMovimiento.SALIDA, "T-ST-1", "DE-03", 2, 7, 5,
                "2026-12-07T12:00:00Z", "OP-001", null, null),
            alertasGeneradas = null
        )
        coEvery { apiInventario.registrarMovimiento(any()) } returns respuesta

        val resultado = repositorio.registrarMovimiento(
            NuevoMovimiento(TipoMovimiento.SALIDA, "T-ST-1", "DE-03", 2, operadorId = "OTRO")
        )

        assertEquals(Instant.parse("2026-12-07T12:00:00Z"), resultado.movimiento.fechaUtc)
        assertEquals(emptyList<Any>(), resultado.alertasGeneradas)
        coVerify { apiInventario.registrarMovimiento(NuevoMovimientoDto(TipoMovimiento.SALIDA, "T-ST-1", "DE-03", 2, null, null)) }
    }

    @Test
    fun valorDesconocidoDelServidorEsRespuestaInvalida() = runTest {
        coEvery { apiInventario.ubicaciones() } returns listOf(UbicacionDto("X", "X", tipo = null, dependeDeId = null, activa = true))
        val error = assertThrows(ReglaNegocioException::class.java) {
            kotlinx.coroutines.runBlocking { repositorio.obtenerUbicaciones("OP-001") }
        }
        assertEquals("RESPUESTA_INVALIDA", error.codigo)
    }

    @Test
    fun tokenVencidoEsSesionInvalidaYPinIncorrectoNo() = runTest {
        coEvery { apiInventario.tablero() } throws errorHttp(401, "SESION_EXPIRADA")
        assertThrows(com.byto.inventario.data.repository.SesionInvalidaException::class.java) {
            kotlinx.coroutines.runBlocking { repositorio.obtenerTablero() }
        }
        // PIN_INCORRECTO también es 401, pero es un error del formulario de login.
        coEvery { apiUsuarios.iniciarSesion(any()) } throws errorHttp(401, "PIN_INCORRECTO")
        val error = assertThrows(ReglaNegocioException::class.java) {
            kotlinx.coroutines.runBlocking { repositorio.autenticar("OP-001", "000000") }
        }
        assertEquals(false, error is com.byto.inventario.data.repository.SesionInvalidaException)
    }

    @Test
    fun sinPermisoEsSinPermisoException() = runTest {
        coEvery { apiInventario.tablero() } throws errorHttp(403, "SIN_PERMISO")
        assertThrows(com.byto.inventario.data.repository.SinPermisoException::class.java) {
            kotlinx.coroutines.runBlocking { repositorio.obtenerTablero() }
        }
    }
}
