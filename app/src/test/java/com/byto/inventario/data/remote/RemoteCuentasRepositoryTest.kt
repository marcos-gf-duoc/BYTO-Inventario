package com.byto.inventario.data.remote

import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionInvalidaException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class RemoteCuentasRepositoryTest {

    private val api: ApiUsuarios = mockk()
    private var avisosSesion = 0
    private val repositorio = RemoteCuentasRepository(api) { avisosSesion++ }

    private fun dto(id: String, estado: String) =
        UsuarioDto(id, "Etiqueta", Perfil.OPERADOR, estado, listOf("T-CC-1"), null, false, false)

    @Test
    fun cadaFiltroPideLoQueCorrespondeAlBackend() = runTest {
        coEvery { api.cuentas("PENDIENTE", null) } returns listOf(dto("OP-003", "PENDIENTE"))
        coEvery { api.cuentas(null, true) } returns emptyList()

        val pendientes = repositorio.listarCuentas(FiltroCuentas.PENDIENTES)
        repositorio.listarCuentas(FiltroCuentas.SOLICITUDES_PIN)

        assertEquals(EstadoCuenta.PENDIENTE, pendientes.single().estado)
        coVerify { api.cuentas(null, true) }
    }

    @Test
    fun rechazoConErrorHttpSeTraduce() = runTest {
        coEvery { api.rechazarSolicitud("OP-001") } returns
            Response.error(409, """{"codigo":"SOLO_PENDIENTES","mensaje":"x"}""".toResponseBody())

        val error = assertThrows(ReglaNegocioException::class.java) { runBlocking { repositorio.rechazarSolicitud("OP-001") } }

        assertEquals("SOLO_PENDIENTES", error.codigo)
    }

    @Test
    fun tokenVencidoAvisaParaCerrarLaSesion() = runTest {
        coEvery { api.cuenta("OP-001") } throws
            HttpException(Response.error<Any>(401, """{"codigo":"SESION_EXPIRADA","mensaje":"x"}""".toResponseBody()))

        assertThrows(SesionInvalidaException::class.java) { runBlocking { repositorio.obtenerCuenta("OP-001") } }

        assertEquals(1, avisosSesion)
    }

    @Test
    fun pinTemporalDevuelveSoloElPin() = runTest {
        coEvery { api.generarPinTemporal("OP-001") } returns PinTemporalDto("OP-001", "482915")
        assertEquals("482915", repositorio.generarPinTemporal("OP-001"))
    }

    @Test
    fun actualizarEnviaElEstadoYLasUbicaciones() = runTest {
        coEvery { api.actualizarCuenta("OP-003", ActualizarCuentaDto("ACTIVO", listOf("T-CC-1"), emptyList())) } returns dto("OP-003", "ACTIVO")
        val cuenta = repositorio.actualizarCuenta("OP-003", EstadoCuenta.ACTIVO, listOf("T-CC-1"), emptyList())
        assertEquals(EstadoCuenta.ACTIVO, cuenta.estado)
    }
}
