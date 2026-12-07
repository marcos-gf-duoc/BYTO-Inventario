package com.byto.inventario.ui.screens

import androidx.lifecycle.SavedStateHandle
import com.byto.inventario.data.fake.FakeInventarioRepository
import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErrorEan
import com.byto.inventario.ui.ReglaCorrutinas
import com.byto.inventario.ui.navigation.Pantalla
import com.byto.inventario.ui.screens.buscar.BuscarCodigoViewModel
import com.byto.inventario.ui.screens.detalle.DetalleProductoViewModel
import com.byto.inventario.ui.screens.inicio.InicioOperadorViewModel
import com.byto.inventario.ui.screens.inventario.InventarioViewModel
import com.byto.inventario.ui.screens.seleccion.SeleccionUbicacionViewModel
import com.byto.inventario.ui.sesionDe
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * ViewModels de consulta: selección (P02), inicio del Operador (P03), inventario (P06),
 * detalle (P07) y búsqueda por código (P08). Los datos vienen del repositorio en memoria
 * (los de DatosSinteticos); los errores, de un repositorio simulado con MockK.
 */
class ConsultaViewModelsTest {

    @get:Rule
    val corrutinas = ReglaCorrutinas()

    private val repo = FakeInventarioRepository(retardoMs = 0)

    /** Un repositorio que falla en todo con el error indicado. */
    private fun repoQueFalla(error: Exception): InventarioRepository = mockk {
        coEvery { obtenerUbicaciones(any()) } throws error
        coEvery { obtenerExistencias(any(), any(), any()) } throws error
        coEvery { obtenerExistencia(any(), any()) } throws error
        coEvery { obtenerMovimientos(any()) } throws error
        coEvery { obtenerAlertas(any(), any(), any()) } throws error
        coEvery { buscarProductoPorEan(any()) } throws error
    }

    // ---------- P02 Selección de ubicación ----------

    @Test
    fun elOperadorVeSusTresTiendas() {
        val vm = SeleccionUbicacionViewModel(repo, sesionDe("OP-001"))
        assertEquals(listOf("T-ST-1", "T-ST-2", "T-ST-3"), vm.estado.value.opciones.map { it.ubicacion.id })
    }

    @Test
    fun elGerenteVeLaTiendaInactivaPeroNoPuedeElegirla() {
        val sesion = sesionDe("GE-001")
        val vm = SeleccionUbicacionViewModel(repo, sesion)
        val inactiva = vm.estado.value.opciones.first { it.ubicacion.id == "T-CC-3" }

        assertFalse(inactiva.seleccionable)
        assertNull(vm.elegir(inactiva))
        assertNull(sesion.ubicacionActiva.value)
        assertTrue(vm.estado.value.opciones.none { it.ubicacion.id == "CM" }) // Casa Matriz no tiene stock
    }

    @Test
    fun elegirUnaUbicacionLaGuardaEnLaSesion() {
        val sesion = sesionDe("EB-001")
        val vm = SeleccionUbicacionViewModel(repo, sesion)
        val tienda = vm.estado.value.opciones.first { it.ubicacion.id == "T-ST-1" }

        assertTrue(tienda.soloConsulta)
        assertEquals(Perfil.ENCARGADO_BODEGA, vm.elegir(tienda))
        assertEquals("T-ST-1", sesion.ubicacionActiva.value?.id)
    }

    @Test
    fun seleccionSinConexionReintentaAlVolver() {
        val vm = SeleccionUbicacionViewModel(repoQueFalla(SinConexionException()), sesionDe("OP-001"))
        assertTrue(vm.estado.value.irASinConexion)
        vm.navegacionSinConexionRealizada()
        assertFalse(vm.estado.value.irASinConexion)
        vm.reintentarSiHaceFalta()
        assertTrue(vm.estado.value.irASinConexion)
    }

    @Test
    fun seleccionSinSesion() {
        assertTrue(SeleccionUbicacionViewModel(repo, SesionRepository()).estado.value.sinSesion)
    }

    @Test
    fun seleccionConErrorDelServidor() {
        assertTrue(SeleccionUbicacionViewModel(repoQueFalla(ReglaNegocioException("X", "x")), sesionDe("OP-001")).estado.value.error)
    }

    // ---------- P03 Inicio del Operador ----------

    @Test
    fun inicioDelOperadorCuentaEstadosYReposiciones() {
        val e = InicioOperadorViewModel(repo, sesionDe("OP-001", "T-ST-1")).estado.value
        assertEquals(1, e.productosBajo)
        assertEquals(1, e.productosCritico)
        assertEquals(1, e.productosSinStock)
        assertEquals("MU-01", e.reposiciones.single().producto.codigoInterno)
        assertEquals("EB-001", e.reposiciones.single().declaradaPorId)
    }

    @Test
    fun inicioDelOperadorErroresYRecarga() {
        assertTrue(InicioOperadorViewModel(repoQueFalla(SinConexionException()), sesionDe("OP-001", "T-ST-1")).estado.value.irASinConexion)
        assertTrue(InicioOperadorViewModel(repoQueFalla(ReglaNegocioException("X", "x")), sesionDe("OP-001", "T-ST-1")).estado.value.error)
        assertTrue(InicioOperadorViewModel(repo, sesionDe("OP-001")).estado.value.sinSesion)

        val vm = InicioOperadorViewModel(repo, sesionDe("OP-001", "T-ST-1"))
        vm.alMostrarse(); vm.alMostrarse()
        assertFalse(vm.estado.value.cargando)
        vm.navegacionSinConexionRealizada()
    }

    // ---------- P06 Inventario ----------

    private fun inventario(filtro: String? = null) = InventarioViewModel(
        repo, sesionDe("OP-001", "T-ST-1"), SavedStateHandle(filtro?.let { mapOf(Pantalla.ARG_ESTADO to it) } ?: emptyMap())
    )

    @Test
    fun inventarioMuestraLos25ProductosYSusCategorias() {
        val e = inventario().estado.value
        assertEquals(25, e.resultados.size)
        assertEquals(5, e.categoriasDisponibles.size)
    }

    @Test
    fun inventarioAbreConElFiltroQueLlegaPorLaRuta() {
        val e = inventario(filtro = "CRITICO").estado.value
        assertEquals(EstadoStock.CRITICO, e.filtro)
        assertEquals(listOf("RH-01"), e.resultados.map { it.producto.codigoInterno })
    }

    @Test
    fun filtroInvalidoEnLaRutaSeIgnora() {
        assertNull(inventario(filtro = "INVENTADO").estado.value.filtro)
    }

    @Test
    fun busquedaSinTildesYFiltrosCombinados() {
        val vm = inventario()
        vm.cambiarBusqueda("AUDIFONOS")
        assertEquals(listOf("TE-01"), vm.estado.value.resultados.map { it.producto.codigoInterno })

        vm.limpiar()
        vm.cambiarCategoria("Muebles")
        vm.cambiarFiltro(EstadoStock.SIN_STOCK)
        assertEquals(listOf("MU-01"), vm.estado.value.resultados.map { it.producto.codigoInterno })

        vm.limpiar()
        assertEquals(25, vm.estado.value.resultados.size)
    }

    @Test
    fun inventarioErroresYRecarga() {
        assertTrue(InventarioViewModel(repoQueFalla(SinConexionException()), sesionDe("OP-001", "T-ST-1"), SavedStateHandle()).estado.value.irASinConexion)
        assertTrue(InventarioViewModel(repoQueFalla(ReglaNegocioException("X", "x")), sesionDe("OP-001", "T-ST-1"), SavedStateHandle()).estado.value.error)
        assertTrue(InventarioViewModel(repo, sesionDe("OP-001"), SavedStateHandle()).estado.value.sinSesion)
        val vm = inventario()
        vm.alMostrarse(); vm.alMostrarse(); vm.navegacionSinConexionRealizada()
        assertEquals(25, vm.estado.value.todas.size)
    }

    // ---------- P07 Detalle ----------

    private fun detalle(codigo: String, repositorio: InventarioRepository = repo, usuario: String = "OP-001") =
        DetalleProductoViewModel(repositorio, sesionDe(usuario, "T-ST-1"), SavedStateHandle(mapOf(Pantalla.ARG_CODIGO_INTERNO to codigo)))

    @Test
    fun detalleConSusMovimientosYPermiso() {
        val e = detalle("DE-03").estado.value
        assertEquals(7, e.detalle?.existencia?.stock)
        assertEquals(listOf("MOV-0002"), e.movimientos.map { it.id })
        assertTrue(e.puedeRegistrar)
        assertFalse(detalle("DE-03", usuario = "EB-001").estado.value.puedeRegistrar)
    }

    @Test
    fun detalleDeUnProductoInexistente() {
        val e = detalle("XX-99").estado.value
        assertTrue(e.error)
        assertTrue(e.noEncontrado)
    }

    @Test
    fun detalleSinConexionYSinSesion() {
        assertTrue(detalle("DE-03", repoQueFalla(SinConexionException())).estado.value.irASinConexion)
        assertTrue(DetalleProductoViewModel(repo, SesionRepository(), SavedStateHandle()).estado.value.sinSesion)
        val vm = detalle("DE-03")
        vm.alMostrarse(); vm.alMostrarse(); vm.navegacionSinConexionRealizada()
        assertNotNull(vm.estado.value.detalle)
    }

    // ---------- P08 Buscar por código ----------

    @Test
    fun codigoMalEscritoMuestraSuErrorSinBuscar() {
        val vm = BuscarCodigoViewModel(repo, sesionDe("OP-001", "T-ST-1"))
        vm.cambiarCodigo("2000000000085") // dígito verificador incorrecto
        vm.buscar()
        assertEquals(ErrorEan.DIGITO_VERIFICADOR_INVALIDO, vm.estado.value.error)
        vm.cambiarCodigo("abc123")
        assertEquals("123", vm.estado.value.codigo) // solo dígitos
    }

    @Test
    fun codigoValidoEncuentraElProducto() {
        val vm = BuscarCodigoViewModel(repo, sesionDe("OP-001", "T-ST-1"))
        vm.cambiarCodigo("2000000000084")
        vm.buscar()
        assertEquals("DE-03", vm.estado.value.resultado?.producto?.codigoInterno)
        assertTrue(vm.estado.value.puedeRegistrar)
    }

    @Test
    fun codigoDelEscanerSeBuscaDeInmediato() {
        val vm = BuscarCodigoViewModel(repo, sesionDe("OP-001", "T-ST-1"))
        vm.usarCodigoEscaneado("2000000000015")
        assertTrue(vm.estado.value.leidoConCamara)
        assertEquals("TE-01", vm.estado.value.resultado?.producto?.codigoInterno)
        // Al volver a la pantalla se repite la búsqueda (el stock pudo cambiar).
        vm.alMostrarse(); vm.alMostrarse()
        assertNotNull(vm.estado.value.resultado)
    }

    @Test
    fun codigoValidoQueNoExiste() {
        val vm = BuscarCodigoViewModel(repo, sesionDe("OP-001", "T-ST-1"))
        vm.cambiarCodigo("2000000000268") // EAN válido, fuera del catálogo
        vm.buscar()
        assertTrue(vm.estado.value.noEncontrado)
    }

    @Test
    fun busquedaSinConexionOConError() {
        val sinRed = BuscarCodigoViewModel(repoQueFalla(SinConexionException()), sesionDe("OP-001", "T-ST-1"))
        sinRed.cambiarCodigo("2000000000084"); sinRed.buscar()
        assertTrue(sinRed.estado.value.irASinConexion)
        sinRed.navegacionSinConexionRealizada()

        val conError = BuscarCodigoViewModel(repoQueFalla(ReglaNegocioException("ERROR_INTERNO", "x")), sesionDe("OP-001", "T-ST-1"))
        conError.cambiarCodigo("2000000000084"); conError.buscar()
        assertTrue(conError.estado.value.falloCarga)

        val sinUbicacion = BuscarCodigoViewModel(repo, sesionDe("OP-001"))
        sinUbicacion.cambiarCodigo("2000000000084"); sinUbicacion.buscar()
        assertTrue(sinUbicacion.estado.value.sinSesion)
    }
}
