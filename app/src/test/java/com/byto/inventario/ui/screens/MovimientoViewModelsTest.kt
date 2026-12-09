package com.byto.inventario.ui.screens

import androidx.lifecycle.SavedStateHandle
import com.byto.inventario.data.fake.FakeInventarioRepository
import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.TipoMovimiento
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.data.repository.SimuladorConexion
import com.byto.inventario.dispositivo.Vibrador
import com.byto.inventario.domain.ErrorValidacion
import com.byto.inventario.ui.ReglaCorrutinas
import com.byto.inventario.ui.navigation.Pantalla
import com.byto.inventario.ui.screens.escaner.EscanearCodigoViewModel
import com.byto.inventario.ui.screens.escaner.PermisoCamara
import com.byto.inventario.ui.screens.movimiento.CambioAlerta
import com.byto.inventario.ui.screens.movimiento.ConfirmacionViewModel
import com.byto.inventario.ui.screens.movimiento.MotivoAjuste
import com.byto.inventario.ui.screens.movimiento.RegistrarMovimientoViewModel
import com.byto.inventario.ui.screens.sinconexion.SinConexionViewModel
import com.byto.inventario.data.repository.FallaConexion
import com.byto.inventario.data.repository.RegistroFallasConexion
import com.byto.inventario.data.repository.ServicioBackend
import com.byto.inventario.ui.sesionDe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Registrar movimiento (P09), confirmación (P10), escáner (P17) y sin conexión (P16). */
class MovimientoViewModelsTest {

    @get:Rule
    val corrutinas = ReglaCorrutinas()

    private val repo = FakeInventarioRepository(retardoMs = 0)

    private fun registrar(codigo: String, repositorio: InventarioRepository = repo, usuario: String = "OP-001") =
        RegistrarMovimientoViewModel(repositorio, sesionDe(usuario, "T-ST-1"), SavedStateHandle(mapOf(Pantalla.ARG_CODIGO_INTERNO to codigo)))

    // ---------- P09 ----------

    @Test
    fun elStockResultanteSeCalculaMientrasSeEscribe() {
        val vm = registrar("DE-03") // stock 7
        assertEquals(8, vm.estado.value.stockResultante) // entrada de 1 por defecto

        vm.cambiarTipo(TipoMovimiento.SALIDA)
        vm.cambiarCantidad("3")
        assertEquals(4, vm.estado.value.stockResultante)
        assertEquals(EstadoStock.CRITICO, vm.estado.value.estadoResultante)

        vm.cambiarCantidad("8")
        assertEquals(ErrorValidacion.STOCK_INSUFICIENTE, vm.estado.value.errorCantidad)
        assertNull(vm.estado.value.stockResultante)
        assertFalse(vm.estado.value.puedeConfirmar)
    }

    @Test
    fun cantidadVaciaYBotonesMasYMenos() {
        val vm = registrar("DE-03")
        vm.cambiarCantidad("")
        assertTrue(vm.estado.value.cantidadVacia)
        vm.sumarUno(); vm.sumarUno()
        assertEquals("2", vm.estado.value.cantidadTexto)
        vm.restarUno(); vm.restarUno(); vm.restarUno()
        assertEquals("0", vm.estado.value.cantidadTexto) // no baja de 0
        vm.cambiarCantidad("12a34567")
        assertEquals("12345", vm.estado.value.cantidadTexto) // solo dígitos y hasta 5
    }

    @Test
    fun elAjusteExigeMotivoYPermiteRestar() {
        val vm = registrar("DE-03")
        vm.cambiarTipo(TipoMovimiento.AJUSTE)
        vm.cambiarSentidoAjuste(sumar = false)
        vm.cambiarCantidad("2")
        assertTrue(vm.estado.value.errorMotivo)

        vm.elegirMotivo(MotivoAjuste.OTRO)
        assertTrue(vm.estado.value.errorMotivo) // "Otro" sin descripción
        vm.cambiarMotivoOtro("Conteo de vitrina")
        assertFalse(vm.estado.value.errorMotivo)
        assertEquals(5, vm.estado.value.stockResultante)
        assertTrue(vm.estado.value.puedeConfirmar)
    }

    @Test
    fun elConteoParteEnElStockActualYMuestraLaDiferencia() {
        val vm = registrar("DE-03")
        vm.cambiarTipo(TipoMovimiento.CONTEO)
        assertEquals("7", vm.estado.value.cantidadTexto)
        vm.cambiarCantidad("5")
        assertEquals(-2, vm.estado.value.diferenciaConteo)
    }

    @Test
    fun observacionLimitadaA200Caracteres() {
        val vm = registrar("DE-03")
        vm.cambiarObservacion("x".repeat(250))
        assertEquals(200, vm.estado.value.observacion.length)
        assertFalse(vm.estado.value.errorObservacion)
    }

    @Test
    fun confirmarRegistraElMovimientoYPreparaLaConfirmacion() {
        val vm = registrar("DE-03")
        vm.cambiarTipo(TipoMovimiento.SALIDA)
        vm.cambiarCantidad("3")
        vm.cambiarObservacion("  Venta  ")

        vm.confirmar()

        val datos = vm.estado.value.registrado!!
        assertEquals("MOV-0007", datos.movimientoId)
        assertTrue(datos.actualizadas.isNotEmpty()) // la alerta de stock bajo pasó a crítico
        vm.navegacionConfirmacionRealizada()
        assertNull(vm.estado.value.registrado)
    }

    @Test
    fun entradaQueRecuperaElStockCierraAlertas() {
        val vm = registrar("MU-01") // stock 0, con stock bajo y reposición abiertas
        vm.cambiarCantidad("12")
        vm.confirmar()
        assertEquals(2, vm.estado.value.registrado!!.cerradas.size)
    }

    @Test
    fun sinPermisoNoSeCargaElFormulario() {
        assertTrue(registrar("DE-03", usuario = "EB-001").estado.value.sinPermiso)
    }

    @Test
    fun rechazoDelServidorAlConfirmar() {
        val falla: InventarioRepository = mockk {
            coEvery { obtenerExistencia(any(), any()) } coAnswers { repo.obtenerExistencia("T-ST-1", "DE-03") }
            coEvery { obtenerAlertas(any(), any(), any()) } returns emptyList()
            coEvery { registrarMovimiento(any()) } throws ReglaNegocioException("STOCK_INSUFICIENTE", "x")
        }
        val vm = registrar("DE-03", falla)
        vm.confirmar()
        assertTrue(vm.estado.value.errorEnvio)
        assertFalse(vm.estado.value.enviando)
    }

    @Test
    fun sinConexionAlCargarReintentaAlVolver() {
        val falla: InventarioRepository = mockk { coEvery { obtenerExistencia(any(), any()) } throws SinConexionException() }
        val vm = registrar("DE-03", falla)
        assertTrue(vm.estado.value.irASinConexion)
        vm.navegacionSinConexionRealizada()
        vm.reintentarSiHaceFalta()
        assertTrue(vm.estado.value.irASinConexion)
    }

    // ---------- P10 ----------

    @Test
    fun laConfirmacionMuestraElMovimientoYSusAlertas() {
        val resultado = runBlocking {
            repo.registrarMovimiento(
                com.byto.inventario.data.model.NuevoMovimiento(TipoMovimiento.CONTEO, "T-ST-1", "TE-02", 4, "OP-001")
            )
        }
        val ids = resultado.alertasGeneradas.joinToString(",") { it.id }
        val vm = ConfirmacionViewModel(
            repo, sesionDe("OP-001", "T-ST-1"),
            SavedStateHandle(mapOf(Pantalla.ARG_MOVIMIENTO_ID to resultado.movimiento.id, Pantalla.ARG_GENERADAS to ids))
        )
        val e = vm.estado.value
        assertEquals(resultado.movimiento.id, e.movimiento?.id)
        assertEquals("TE-02", e.producto?.codigoInterno)
        assertEquals(listOf(CambioAlerta.NUEVA, CambioAlerta.NUEVA), e.alertas.map { it.cambio }) // descalce + stock crítico
    }

    @Test
    fun confirmacionDeUnMovimientoInexistenteEsError() {
        val vm = ConfirmacionViewModel(repo, sesionDe("OP-001", "T-ST-1"), SavedStateHandle(mapOf(Pantalla.ARG_MOVIMIENTO_ID to "MOV-9999")))
        assertTrue(vm.estado.value.error)
    }

    @Test
    fun confirmacionSinConexionYSinSesion() {
        val falla: InventarioRepository = mockk {
            coEvery { obtenerMovimientos(any()) } throws SinConexionException()
            coEvery { obtenerAlertas(any(), any(), any()) } throws SinConexionException()
        }
        val vm = ConfirmacionViewModel(falla, sesionDe("OP-001", "T-ST-1"), SavedStateHandle())
        assertTrue(vm.estado.value.irASinConexion)
        vm.navegacionSinConexionRealizada(); vm.reintentarSiHaceFalta()
        assertTrue(ConfirmacionViewModel(repo, sesionDe("OP-001"), SavedStateHandle()).estado.value.sinSesion)
    }

    // ---------- P17 Escáner ----------

    @Test
    fun elEscanerAceptaSoloUnEan13ValidoYVibraUnaVez() {
        val vibrador: Vibrador = mockk(relaxed = true)
        val vm = EscanearCodigoViewModel(vibrador)
        vm.alResolverPermiso(concedido = true)
        assertEquals(PermisoCamara.CONCEDIDO, vm.estado.value.permiso)

        vm.alDetectarCodigos(listOf("https://ejemplo.cl"))
        assertTrue(vm.estado.value.codigoInvalido)

        vm.alDetectarCodigos(listOf("QR", "2000000000084"))
        assertEquals("2000000000084", vm.estado.value.codigoLeido)
        vm.alDetectarCodigos(listOf("2000000000015")) // ya leyó uno: se ignora
        assertEquals("2000000000084", vm.estado.value.codigoLeido)
        verify(exactly = 1) { vibrador.vibrarLectura() }
    }

    @Test
    fun permisoDenegadoLinternaYCamaraNoDisponible() {
        val vm = EscanearCodigoViewModel(mockk(relaxed = true))
        vm.alResolverPermiso(concedido = false)
        assertEquals(PermisoCamara.DENEGADO, vm.estado.value.permiso)
        vm.alternarLinterna()
        assertTrue(vm.estado.value.linternaEncendida)
        vm.alFallarCamara()
        assertTrue(vm.estado.value.camaraNoDisponible)
    }

    // ---------- P16 ----------

    @Test
    fun elInterruptorOcultoCambiaLaConexionSimulada() {
        val simulador = object : SimuladorConexion { override var sinConexion = false }
        val vm = SinConexionViewModel(simulador, RegistroFallasConexion())
        vm.alternarConexionSimulada()
        assertTrue(simulador.sinConexion)
        assertTrue(vm.conexionSimuladaCortada.value)
        assertNull(vm.falla)
    }

    @Test
    fun p16MuestraQueServicioNoResponde() {
        val simulador = object : SimuladorConexion { override var sinConexion = false }
        val registro = RegistroFallasConexion()
        registro.registrar(ServicioBackend.INVENTARIO, codigoHttp = null)
        val vm = SinConexionViewModel(simulador, registro)
        assertEquals(FallaConexion.INVENTARIO_NO_RESPONDE, vm.falla)
    }
}
