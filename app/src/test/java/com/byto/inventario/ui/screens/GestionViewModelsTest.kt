package com.byto.inventario.ui.screens

import android.net.Uri
import com.byto.inventario.data.fake.FakeInventarioRepository
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoAlerta
import com.byto.inventario.data.model.TipoMovimiento
import com.byto.inventario.data.model.TipoUbicacion
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.data.model.Usuario
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.dispositivo.EscritorArchivos
import com.byto.inventario.domain.ErrorReposicion
import com.byto.inventario.domain.TipoReporte
import com.byto.inventario.ui.ReglaCorrutinas
import com.byto.inventario.ui.screens.alertas.AlertasViewModel
import com.byto.inventario.ui.screens.alertas.MensajeAlertas
import com.byto.inventario.ui.screens.exportar.AlcanceReporte
import com.byto.inventario.ui.screens.exportar.ErrorGuardado
import com.byto.inventario.ui.screens.exportar.ExportarReporteViewModel
import com.byto.inventario.ui.screens.historial.HistorialViewModel
import com.byto.inventario.ui.screens.reposicion.DeclararReposicionViewModel
import com.byto.inventario.ui.screens.ubicaciones.AdministrarUbicacionesViewModel
import com.byto.inventario.ui.sesionDe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

/** Alertas (P11), reposición (P12), historial (P13), ubicaciones (P14) y exportar (P15). */
class GestionViewModelsTest {

    @get:Rule
    val corrutinas = ReglaCorrutinas()

    private val repo = FakeInventarioRepository(retardoMs = 0)

    private fun repoQueFalla(error: Exception): InventarioRepository = mockk {
        coEvery { obtenerUbicaciones(any()) } throws error
        coEvery { obtenerAlertas(any(), any(), any()) } throws error
        coEvery { obtenerMovimientos(any()) } throws error
        coEvery { obtenerOperadores() } throws error
        coEvery { obtenerExistencias(any(), any(), any()) } throws error
    }

    // ---------- P11 Alertas ----------

    @Test
    fun alertasOrdenadasConReposicionesYDescalcesPrimero() {
        val vm = AlertasViewModel(repo, sesionDe("EB-001", "B-ST-1"))
        val tipos = vm.estado.value.visibles.map { it.alerta.tipo }
        assertEquals(7, tipos.size)
        assertEquals(TipoAlerta.REPOSICION, tipos[0])
        assertEquals(TipoAlerta.DESCALCE, tipos[1])
        assertTrue(vm.estado.value.puedeRevisar)
        assertEquals("OP-001", vm.estado.value.visibles[1].operadorConteo)
    }

    @Test
    fun filtrarYMarcarUnDescalceComoRevisado() {
        val vm = AlertasViewModel(repo, sesionDe("GE-001", "T-ST-1"))
        vm.cambiarFiltro(TipoAlerta.DESCALCE)
        val descalce = vm.estado.value.visibles.single()

        vm.marcarRevisado(descalce.alerta.id)

        assertEquals(MensajeAlertas.DESCALCE_REVISADO, vm.estado.value.mensaje)
        assertTrue(vm.estado.value.visibles.isEmpty())
        vm.mensajeMostrado()
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun revisarUnaAlertaQueYaNoEsRevisableRecarga() {
        val vm = AlertasViewModel(repo, sesionDe("GE-001", "T-ST-1"))
        vm.marcarRevisado("ALE-0001") // es de stock bajo, no un descalce
        assertEquals(MensajeAlertas.YA_NO_REVISABLE, vm.estado.value.mensaje)
    }

    @Test
    fun elOperadorNoRevisaYSoloVeSusTiendas() {
        val e = AlertasViewModel(repo, sesionDe("OP-002", "T-LS-1")).estado.value
        assertFalse(e.puedeRevisar)
        assertTrue(e.visibles.isEmpty()) // La Serena no tiene alertas iniciales
    }

    @Test
    fun alertasConErrores() {
        assertTrue(AlertasViewModel(repoQueFalla(SinConexionException()), sesionDe("OP-001")).estado.value.irASinConexion)
        assertTrue(AlertasViewModel(repoQueFalla(ReglaNegocioException("X", "x")), sesionDe("OP-001")).estado.value.error)
        assertTrue(AlertasViewModel(repo, SesionRepository()).estado.value.sinSesion)
        val vm = AlertasViewModel(repo, sesionDe("OP-001"))
        vm.alMostrarse(); vm.alMostrarse(); vm.navegacionSinConexionRealizada()
        assertEquals(6, vm.estado.value.todas.size)
    }

    // ---------- P12 Reposición ----------

    @Test
    fun reposicionValidaPorCampoYDeclara() {
        val vm = DeclararReposicionViewModel(repo, sesionDe("EB-001", "B-ST-1"))
        assertEquals(listOf("T-ST-1", "T-ST-2", "T-ST-3"), vm.estado.value.tiendas.map { it.id })

        vm.declarar()
        assertEquals(ErrorReposicion.TIENDA_OBLIGATORIA, vm.estado.value.errores.tienda)

        vm.elegirTienda("T-ST-1")
        assertEquals("MU-01", vm.estado.value.productos.first().producto.codigoInterno) // menor stock primero
        vm.elegirProducto("MU-01")
        assertEquals(ErrorReposicion.REPOSICION_YA_ABIERTA, vm.estado.value.errores.producto)

        vm.elegirProducto("TE-03")
        vm.cambiarObservacion("Antes del feriado")
        vm.declarar()
        assertEquals("T-ST-1", vm.estado.value.declarada?.tiendaId)
        assertNull(vm.estado.value.codigoInterno) // listo para declarar otra
        vm.avisoMostrado()
        assertNull(vm.estado.value.declarada)
    }

    @Test
    fun reposicionObservacionLarga() {
        val vm = DeclararReposicionViewModel(repo, sesionDe("EB-001", "B-ST-1"))
        vm.cambiarObservacion("x".repeat(201))
        assertEquals(ErrorReposicion.OBSERVACION_MUY_LARGA, vm.estado.value.errores.observacion)
    }

    @Test
    fun reposicionConErrores() {
        val sinRed = DeclararReposicionViewModel(repoQueFalla(SinConexionException()), sesionDe("EB-001", "B-ST-1"))
        assertTrue(sinRed.estado.value.irASinConexion)
        sinRed.navegacionSinConexionRealizada()
        sinRed.alMostrarse() // sin tiendas: reintenta
        assertTrue(DeclararReposicionViewModel(repoQueFalla(ReglaNegocioException("X", "x")), sesionDe("EB-001")).estado.value.error)
        assertTrue(DeclararReposicionViewModel(repo, SesionRepository()).estado.value.sinSesion)
    }

    @Test
    fun reposicionRechazadaPorElServidor() {
        val falla: InventarioRepository = mockk {
            coEvery { obtenerUbicaciones(any()) } coAnswers { repo.obtenerUbicaciones("EB-001") }
            coEvery { obtenerAlertas(any(), any(), any()) } returns emptyList()
            coEvery { obtenerExistencias(any(), any(), any()) } coAnswers { repo.obtenerExistencias("T-ST-2") }
            coEvery { declararReposicion(any(), any(), any(), any()) } throws ReglaNegocioException("REPOSICION_YA_ABIERTA", "x")
        }
        val vm = DeclararReposicionViewModel(falla, sesionDe("EB-001", "B-ST-1"))
        vm.elegirTienda("T-ST-2"); vm.elegirProducto("TE-01"); vm.declarar()
        assertEquals(ErrorReposicion.REPOSICION_YA_ABIERTA, vm.estado.value.errores.producto)
    }

    // ---------- P13 Historial ----------

    @Test
    fun elOperadorSoloVeSusMovimientos() {
        val vm = HistorialViewModel(repo, sesionDe("OP-001", "T-ST-1"))
        assertTrue(vm.estado.value.operadorFijo)
        assertEquals(5, vm.estado.value.movimientos.size)
        vm.elegirOperador("OP-002") // se ignora
        assertEquals("OP-001", vm.estado.value.operadorId)
    }

    @Test
    fun elGerenteFiltraPorUbicacionTipoYFechas() {
        val vm = HistorialViewModel(repo, sesionDe("GE-001", "T-ST-1"))
        assertEquals(listOf("OP-001", "OP-002"), vm.estado.value.operadores)
        assertEquals(6, vm.estado.value.movimientos.size)

        vm.elegirUbicacion("T-ST-1")
        vm.elegirTipo(TipoMovimiento.SALIDA)
        assertEquals(2, vm.estado.value.movimientos.size)
        assertTrue(vm.estado.value.hayFiltros)

        vm.limpiarFiltros()
        vm.elegirDesde(LocalDate.of(2026, 10, 17))
        vm.elegirHasta(LocalDate.of(2026, 10, 17))
        assertEquals(2, vm.estado.value.movimientos.size)

        vm.elegirOperador("OP-002")
        assertTrue(vm.estado.value.movimientos.isEmpty())
    }

    @Test
    fun rangoDeFechasInvertidoNoBusca() {
        val vm = HistorialViewModel(repo, sesionDe("GE-001"))
        vm.elegirDesde(LocalDate.of(2026, 10, 18))
        vm.elegirHasta(LocalDate.of(2026, 10, 16))
        assertTrue(vm.estado.value.errorRango)
        assertTrue(vm.estado.value.movimientos.isEmpty())
    }

    @Test
    fun historialConErrores() {
        assertTrue(HistorialViewModel(repoQueFalla(SinConexionException()), sesionDe("GE-001")).estado.value.irASinConexion)
        assertTrue(HistorialViewModel(repoQueFalla(ReglaNegocioException("X", "x")), sesionDe("GE-001")).estado.value.error)
        assertTrue(HistorialViewModel(repo, SesionRepository()).estado.value.sinSesion)
        val vm = HistorialViewModel(repo, sesionDe("EB-001"))
        vm.alMostrarse(); vm.alMostrarse(); vm.navegacionSinConexionRealizada()
        assertEquals(5, vm.estado.value.movimientos.size) // sin el de La Serena
    }

    // ---------- P14 Ubicaciones (Administrador) ----------

    private val admin = Usuario("AD-001", "Administrador BYTO", Perfil.ADMINISTRADOR, emptyList())
    private val tiendaInactiva = Ubicacion("T-CC-3", "BYTO Concepción Sur", TipoUbicacion.TIENDA, "B-CC-1", false)
    private val bodega = Ubicacion("B-CC-1", "Bodega Regional Concepción", TipoUbicacion.BODEGA, "CM", true)

    private fun repoAdmin(): InventarioRepository = mockk {
        coEvery { obtenerUbicaciones("AD-001") } returns listOf(
            Ubicacion("CM", "Casa Matriz BYTO", TipoUbicacion.ADMINISTRATIVA, null, true), bodega, tiendaInactiva
        )
        coEvery { cambiarEstadoUbicacion("T-CC-3", true) } returns tiendaInactiva.copy(activa = true)
        coEvery { cambiarEstadoUbicacion("B-CC-1", false) } throws ReglaNegocioException("X", "x")
    }

    @Test
    fun ubicacionesAgrupadasActivarYDesactivarConConfirmacion() {
        val vm = AdministrarUbicacionesViewModel(repoAdmin(), SesionRepository().apply { iniciarSesion(admin) })
        assertEquals("Concepción", vm.estado.value.grupos.single().region)
        assertEquals(1, vm.estado.value.activas)

        vm.alTocarInterruptor(tiendaInactiva) // activar es inmediato
        assertEquals(2, vm.estado.value.activas)
        vm.avisoMostrado()

        vm.alTocarInterruptor(bodega) // desactivar pide confirmar
        assertEquals(bodega, vm.estado.value.porDesactivar)
        vm.cancelarDesactivar()
        assertNull(vm.estado.value.porDesactivar)

        vm.alTocarInterruptor(bodega)
        vm.confirmarDesactivar()
        assertTrue(vm.estado.value.errorCambio)
    }

    @Test
    fun elGerenteYaNoAdministraUbicaciones() {
        assertTrue(AdministrarUbicacionesViewModel(repo, sesionDe("GE-001")).estado.value.sinPermiso)
        assertTrue(AdministrarUbicacionesViewModel(repo, SesionRepository()).estado.value.sinSesion)
        val sinRed = AdministrarUbicacionesViewModel(repoQueFalla(SinConexionException()), SesionRepository().apply { iniciarSesion(admin) })
        assertTrue(sinRed.estado.value.irASinConexion)
        sinRed.navegacionSinConexionRealizada(); sinRed.alMostrarse(); sinRed.alMostrarse()
    }

    // ---------- P15 Exportar ----------

    @Test
    fun exportarValidaPideDestinoYEscribeElCsv() {
        val escritor: EscritorArchivos = mockk(relaxUnitFun = true)
        val texto = slot<String>()
        coEvery { escritor.escribir(any(), capture(texto)) } returns Unit
        val vm = ExportarReporteViewModel(repo, sesionDe("GE-001"), escritor)

        vm.solicitarExportar()
        assertTrue(vm.estado.value.errores.tipo && vm.estado.value.errores.ubicacion)

        vm.elegirTipo(TipoReporte.MOVIMIENTOS)
        vm.elegirAlcance(AlcanceReporte.Una("T-ST-1"))
        vm.solicitarExportar()
        assertTrue(vm.estado.value.pedirDestino!!.startsWith("byto_movimientos_T-ST-1_"))
        vm.destinoSolicitado()

        vm.guardarEn(mockk<Uri>())
        assertTrue(texto.captured.contains("MOV-0002"))
        assertFalse(texto.captured.contains("MOV-0006")) // es de La Serena
        assertTrue(vm.estado.value.guardado!!.endsWith(".csv"))
        vm.avisoMostrado()
    }

    @Test
    fun exportarStockYAlertasDeTodasLasUbicaciones() {
        val escritor: EscritorArchivos = mockk()
        val texto = slot<String>()
        coEvery { escritor.escribir(any(), capture(texto)) } returns Unit
        val vm = ExportarReporteViewModel(repo, sesionDe("GE-001"), escritor)
        vm.elegirAlcance(AlcanceReporte.Todas)

        vm.elegirTipo(TipoReporte.STOCK); vm.solicitarExportar(); vm.guardarEn(mockk())
        assertEquals(12 * 25 + 1, texto.captured.trimEnd().lines().size) // encabezado + 300 filas

        vm.elegirTipo(TipoReporte.ALERTAS); vm.solicitarExportar(); vm.guardarEn(mockk())
        assertTrue(texto.captured.contains("ALE-0007"))
    }

    @Test
    fun exportarSinDestinoOConErrorAlEscribir() {
        val escritor: EscritorArchivos = mockk()
        coEvery { escritor.escribir(any(), any()) } throws IOException("disco lleno")
        val vm = ExportarReporteViewModel(repo, sesionDe("GE-001"), escritor)
        vm.elegirTipo(TipoReporte.STOCK); vm.elegirAlcance(AlcanceReporte.Una("T-ST-1"))

        vm.guardarEn(null)
        assertEquals(ErrorGuardado.SIN_DESTINO, vm.estado.value.errorGuardado)
        vm.guardarEn(mockk())
        assertEquals(ErrorGuardado.NO_SE_PUDO_ESCRIBIR, vm.estado.value.errorGuardado)
        coVerify(exactly = 1) { escritor.escribir(any(), any()) }
    }

    @Test
    fun exportarConErrores() {
        assertTrue(ExportarReporteViewModel(repoQueFalla(SinConexionException()), sesionDe("GE-001"), mockk()).estado.value.irASinConexion)
        assertTrue(ExportarReporteViewModel(repoQueFalla(ReglaNegocioException("X", "x")), sesionDe("GE-001"), mockk()).estado.value.error)
        assertTrue(ExportarReporteViewModel(repo, SesionRepository(), mockk()).estado.value.sinSesion)
        val vm = ExportarReporteViewModel(repoQueFalla(SinConexionException()), sesionDe("GE-001"), mockk())
        vm.navegacionSinConexionRealizada(); vm.alMostrarse()
    }
}
