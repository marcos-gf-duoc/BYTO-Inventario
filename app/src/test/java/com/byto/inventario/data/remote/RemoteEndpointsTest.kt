package com.byto.inventario.data.remote

import com.byto.inventario.data.model.EstadoAlerta
import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.FiltroMovimientos
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoAlerta
import com.byto.inventario.data.model.TipoMovimiento
import com.byto.inventario.data.model.TipoUbicacion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.time.Instant

/** El resto de los endpoints: cada función arma la petición correcta y convierte la respuesta. */
class RemoteEndpointsTest {

    private val apiUsuarios: ApiUsuarios = mockk()
    private val apiInventario: ApiInventario = mockk()
    private val repo = RemoteInventarioRepository(apiUsuarios, apiInventario, TokenSesion())
    private val cuentas = RemoteCuentasRepository(apiUsuarios)

    private val ubicacion = UbicacionDto("T-CC-3", "BYTO Concepción Sur", TipoUbicacion.TIENDA, "B-CC-1", true)
    private val alerta = AlertaDto("ALE-0008", TipoAlerta.REPOSICION, "T-ST-2", "TE-03", EstadoAlerta.ABIERTA,
        "2026-12-07T12:00:00Z", null, null, null, "EB-001", "Antes del feriado")
    private val movimiento = MovimientoDto("MOV-0001", TipoMovimiento.ENTRADA, "T-ST-1", "TE-01", 8, 10, 18,
        "2026-10-16T13:10:00Z", "OP-001", null, "Recepción semanal")

    @Test
    fun ubicacionesYDetalle() = runTest {
        coEvery { apiInventario.cambiarEstadoUbicacion("T-CC-3", CambioEstadoUbicacionDto(true)) } returns ubicacion
        coEvery { apiInventario.existencia("T-ST-1", "DE-03") } returns ExistenciaDetalleDto(
            ExistenciaDto("T-ST-1", "DE-03", 7, 10), ProductoDto("2000000000084", "DE-03", "Mat de yoga", "Deportes"), EstadoStock.BAJO
        )
        assertTrue(repo.cambiarEstadoUbicacion("T-CC-3", true).activa)
        assertEquals(EstadoStock.BAJO, repo.obtenerExistencia("T-ST-1", "DE-03").estado)
    }

    @Test
    fun historialEnviaLasFechasEnIsoUtc() = runTest {
        coEvery { apiInventario.movimientos(any(), any(), any(), any(), any()) } returns listOf(movimiento)
        val desde = Instant.parse("2026-10-16T03:00:00Z")
        val lista = repo.obtenerMovimientos(FiltroMovimientos(ubicacionId = "T-ST-1", tipo = TipoMovimiento.ENTRADA, desde = desde))
        assertEquals("Recepción semanal", lista.single().observacion)
        coVerify { apiInventario.movimientos("T-ST-1", null, TipoMovimiento.ENTRADA, "2026-10-16T03:00:00Z", null) }
    }

    @Test
    fun alertasReposicionYRevision() = runTest {
        coEvery { apiInventario.alertas(null, TipoAlerta.REPOSICION, EstadoAlerta.ABIERTA) } returns listOf(alerta)
        coEvery { apiInventario.declararReposicion(NuevaReposicionDto("T-ST-2", "TE-03", "Antes del feriado")) } returns alerta
        coEvery { apiInventario.cambiarEstadoAlerta("ALE-0002", CambioEstadoAlertaDto(EstadoAlerta.REVISADA)) } returns
            alerta.copy(id = "ALE-0002", tipo = TipoAlerta.DESCALCE, estado = EstadoAlerta.REVISADA)

        assertEquals("EB-001", repo.obtenerAlertas(tipo = TipoAlerta.REPOSICION, estado = EstadoAlerta.ABIERTA).single().declaradaPorId)
        assertEquals("ALE-0008", repo.declararReposicion("T-ST-2", "TE-03", "IGNORADO", "Antes del feriado").id)
        assertEquals(EstadoAlerta.REVISADA, repo.marcarDescalceRevisado("ALE-0002").estado)
    }

    @Test
    fun tableroYOperadores() = runTest {
        coEvery { apiInventario.tablero() } returns TableroDto(listOf(ResumenUbicacionDto(ubicacion, 0, 0, 0, 0, 25, 0)), 7)
        coEvery { apiUsuarios.operadores() } returns listOf("OP-001", "OP-002")
        assertEquals(25, repo.obtenerTablero().resumenes.single().productosSinStock)
        assertEquals(2, repo.obtenerOperadores().size)
    }

    @Test
    fun registroRecuperacionPerfilYPin() = runTest {
        val dto = UsuarioDto("OP-004", "Operario Norte", Perfil.OPERADOR, "PENDIENTE", null, null, null, null)
        coEvery { apiUsuarios.registrar(RegistroDto(Perfil.OPERADOR, "Operario Norte", "482915", "482915")) } returns dto
        coEvery { apiUsuarios.solicitarRecuperacion(RecuperacionDto("OP-001")) } returns Response.success(202, Unit)
        coEvery { apiUsuarios.editarPerfil(EditarPerfilDto("Operario Centro")) } returns dto.copy(etiqueta = "Operario Centro", estado = "ACTIVO")
        coEvery { apiUsuarios.cambiarPin(CambioPinDto("482915", "590374", "590374")) } returns dto.copy(estado = "ACTIVO", debeCambiarPin = false)
        coEvery { apiUsuarios.cuenta("OP-004") } returns dto
        coEvery { apiUsuarios.cuentas("INACTIVO", null) } returns emptyList()
        coEvery { apiUsuarios.cuentas("ACTIVO", null) } returns emptyList()
        coEvery { apiUsuarios.cuentas(null, null) } returns listOf(dto)

        assertEquals("OP-004", cuentas.registrar(Perfil.OPERADOR, " Operario Norte ", "482915", "482915").id)
        cuentas.solicitarRecuperacion(" OP-001 ")
        assertEquals("Operario Centro", cuentas.editarEtiqueta("Operario Centro").etiqueta)
        assertEquals(false, cuentas.cambiarPin("482915", "590374", "590374").debeCambiarPin)
        assertEquals("OP-004", cuentas.obtenerCuenta("OP-004").id)
        assertEquals(1, cuentas.listarCuentas(com.byto.inventario.data.model.FiltroCuentas.TODAS).size)
        cuentas.listarCuentas(com.byto.inventario.data.model.FiltroCuentas.ACTIVAS)
        cuentas.listarCuentas(com.byto.inventario.data.model.FiltroCuentas.INACTIVAS)
    }

    @Test
    fun recuperacionRechazadaSeTraduce() = runTest {
        coEvery { apiUsuarios.solicitarRecuperacion(any()) } returns
            Response.error(400, """{"codigo":"DATOS_INVALIDOS","mensaje":"x"}""".toResponseBody())
        val error = runCatching { cuentas.solicitarRecuperacion("") }.exceptionOrNull()
        assertEquals("DATOS_INVALIDOS", (error as com.byto.inventario.data.repository.ReglaNegocioException).codigo)
    }
}
