package com.byto.inventario.ui.screens.administrador

import androidx.lifecycle.SavedStateHandle
import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoUbicacion
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.data.model.Usuario
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErrorCuenta
import com.byto.inventario.ui.navigation.Pantalla
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * ViewModels del Administrador (P18, P19, P20) con repositorios simulados por MockK.
 * UnconfinedTestDispatcher: las corrutinas de viewModelScope corren de inmediato (guía 1 del curso).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdministradorViewModelsTest {

    private val cuentas: CuentasRepository = mockk(relaxUnitFun = true)
    private val inventario: InventarioRepository = mockk()
    private lateinit var sesion: SesionRepository

    private val admin = Usuario("AD-001", "Administrador BYTO", Perfil.ADMINISTRADOR, emptyList())

    private fun cuenta(id: String, perfil: Perfil, estado: EstadoCuenta, ubicaciones: List<String> = emptyList(), pidePin: Boolean = false) =
        Cuenta(id, "Etiqueta", perfil, estado, ubicaciones, emptyList(), debeCambiarPin = false, solicitaRestablecimiento = pidePin)

    private val ubicaciones = listOf(
        Ubicacion("B-CC-1", "Bodega Regional Concepción", TipoUbicacion.BODEGA, "CM", true),
        Ubicacion("T-CC-1", "BYTO Concepción Centro", TipoUbicacion.TIENDA, "B-CC-1", true),
        Ubicacion("T-CC-2", "BYTO Concepción Norte", TipoUbicacion.TIENDA, "B-CC-1", true),
        Ubicacion("T-ST-1", "BYTO Santiago Centro", TipoUbicacion.TIENDA, "B-ST-1", true)
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        sesion = SesionRepository().apply { iniciarSesion(admin) }
        coEvery { inventario.obtenerUbicaciones("AD-001") } returns ubicaciones
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun editar(id: String) =
        EditarCuentaViewModel(cuentas, inventario, sesion, SavedStateHandle(mapOf(Pantalla.ARG_USUARIO_ID to id)))

    // ---------- P18 ----------

    @Test
    fun inicioCuentaLasCuentasDeCadaEstado() {
        coEvery { cuentas.listarCuentas(FiltroCuentas.TODAS) } returns listOf(
            cuenta("OP-003", Perfil.OPERADOR, EstadoCuenta.PENDIENTE),
            cuenta("OP-001", Perfil.OPERADOR, EstadoCuenta.ACTIVO, pidePin = true),
            cuenta("GE-001", Perfil.GERENTE, EstadoCuenta.ACTIVO),
            cuenta("OP-002", Perfil.OPERADOR, EstadoCuenta.INACTIVO)
        )
        val estado = InicioAdministradorViewModel(cuentas, sesion).estado.value

        assertEquals(1, estado.pendientes)
        assertEquals(1, estado.solicitudesPin)
        assertEquals(2, estado.activas)
        assertEquals(1, estado.inactivas)
        assertFalse(estado.cargando)
    }

    @Test
    fun unGerenteNoEntraAlInicioDelAdministrador() {
        sesion.iniciarSesion(Usuario("GE-001", "Gerente", Perfil.GERENTE, emptyList()))
        val estado = InicioAdministradorViewModel(cuentas, sesion).estado.value
        assertTrue(estado.sinSesion)
        coVerify(exactly = 0) { cuentas.listarCuentas(any()) }
    }

    @Test
    fun inicioSinConexionPideMostrarP16() {
        coEvery { cuentas.listarCuentas(any()) } throws SinConexionException()
        assertTrue(InicioAdministradorViewModel(cuentas, sesion).estado.value.irASinConexion)
    }

    // ---------- P19 ----------

    @Test
    fun laListaUsaElFiltroQueLlegaPorLaRutaYPuedeCambiarlo() {
        coEvery { cuentas.listarCuentas(FiltroCuentas.SOLICITUDES_PIN) } returns listOf(cuenta("OP-001", Perfil.OPERADOR, EstadoCuenta.ACTIVO, pidePin = true))
        coEvery { cuentas.listarCuentas(FiltroCuentas.INACTIVAS) } returns emptyList()
        val vm = GestionUsuariosViewModel(cuentas, sesion, SavedStateHandle(mapOf(Pantalla.ARG_FILTRO to "SOLICITUDES_PIN")))

        assertEquals(FiltroCuentas.SOLICITUDES_PIN, vm.estado.value.filtro)
        assertEquals(listOf("OP-001"), vm.estado.value.cuentas.map { it.id })

        vm.cambiarFiltro(FiltroCuentas.INACTIVAS)
        assertEquals(emptyList<Cuenta>(), vm.estado.value.cuentas)
    }

    @Test
    fun errorDelServidorEnLaListaSeMuestraComoError() {
        coEvery { cuentas.listarCuentas(any()) } throws ReglaNegocioException("SIN_PERMISO", "x")
        assertTrue(GestionUsuariosViewModel(cuentas, sesion, SavedStateHandle()).estado.value.error)
    }

    // ---------- P20 ----------

    @Test
    fun aprobarSinTiendasMuestraElErrorDelCampoYNoEnvia() {
        coEvery { cuentas.obtenerCuenta("OP-003") } returns cuenta("OP-003", Perfil.OPERADOR, EstadoCuenta.PENDIENTE)
        val vm = editar("OP-003")

        assertNull(vm.estado.value.errorUbicaciones) // formulario recién abierto: sin errores a la vista
        vm.aprobar()

        assertEquals(ErrorCuenta.TIENDAS_OBLIGATORIAS, vm.estado.value.errorUbicaciones)
        coVerify(exactly = 0) { cuentas.actualizarCuenta(any(), any(), any(), any()) }
    }

    @Test
    fun alElegirUnaTiendaElErrorDesaparece() {
        coEvery { cuentas.obtenerCuenta("OP-003") } returns cuenta("OP-003", Perfil.OPERADOR, EstadoCuenta.PENDIENTE)
        val vm = editar("OP-003")
        vm.aprobar()

        vm.alternarTienda("T-CC-1")

        assertNull(vm.estado.value.errorUbicaciones)
    }

    @Test
    fun aprobarUnOperadorEnviaSusTiendasOrdenadas() {
        coEvery { cuentas.obtenerCuenta("OP-003") } returns cuenta("OP-003", Perfil.OPERADOR, EstadoCuenta.PENDIENTE)
        coEvery { cuentas.actualizarCuenta("OP-003", EstadoCuenta.ACTIVO, listOf("T-CC-1", "T-CC-2"), emptyList()) } returns
            cuenta("OP-003", Perfil.OPERADOR, EstadoCuenta.ACTIVO, listOf("T-CC-1", "T-CC-2"))
        val vm = editar("OP-003")
        vm.alternarTienda("T-CC-2")
        vm.alternarTienda("T-CC-1")

        vm.aprobar()

        assertEquals(EstadoCuenta.ACTIVO, vm.estado.value.cuenta?.estado)
        assertEquals(MensajeCuenta.APROBADA, vm.estado.value.mensaje)
    }

    @Test
    fun elegirUnaBodegaProponeSusTiendasParaConsulta() {
        coEvery { cuentas.obtenerCuenta("EB-002") } returns cuenta("EB-002", Perfil.ENCARGADO_BODEGA, EstadoCuenta.PENDIENTE)
        val vm = editar("EB-002")

        vm.elegirBodega("B-CC-1")

        assertEquals(setOf("T-CC-1", "T-CC-2"), vm.estado.value.consultaElegidas)
        assertEquals(listOf("T-CC-1", "T-CC-2"), vm.estado.value.tiendasDeLaBodega.map { it.id })
    }

    @Test
    fun desactivarPideConfirmacionAntesDeEnviar() {
        coEvery { cuentas.obtenerCuenta("OP-001") } returns cuenta("OP-001", Perfil.OPERADOR, EstadoCuenta.ACTIVO, listOf("T-ST-1"))
        coEvery { cuentas.actualizarCuenta("OP-001", EstadoCuenta.INACTIVO, listOf("T-ST-1"), emptyList()) } returns
            cuenta("OP-001", Perfil.OPERADOR, EstadoCuenta.INACTIVO, listOf("T-ST-1"))
        val vm = editar("OP-001")

        vm.pedirDesactivar()
        assertEquals(ConfirmacionCuenta.DESACTIVAR, vm.estado.value.confirmar)
        coVerify(exactly = 0) { cuentas.actualizarCuenta(any(), any(), any(), any()) }

        vm.confirmar()
        assertEquals(EstadoCuenta.INACTIVO, vm.estado.value.cuenta?.estado)
        assertEquals(MensajeCuenta.DESACTIVADA, vm.estado.value.mensaje)
    }

    @Test
    fun rechazarUnaSolicitudCierraLaPantalla() {
        coEvery { cuentas.obtenerCuenta("OP-003") } returns cuenta("OP-003", Perfil.OPERADOR, EstadoCuenta.PENDIENTE)
        val vm = editar("OP-003")

        vm.pedirRechazar()
        vm.confirmar()

        coVerify { cuentas.rechazarSolicitud("OP-003") }
        assertTrue(vm.estado.value.cerrar)
    }

    @Test
    fun elPinTemporalSeMuestraUnaSolaVez() {
        coEvery { cuentas.obtenerCuenta("OP-001") } returns cuenta("OP-001", Perfil.OPERADOR, EstadoCuenta.ACTIVO, listOf("T-ST-1"))
        coEvery { cuentas.generarPinTemporal("OP-001") } returns "482915"
        val vm = editar("OP-001")

        vm.pedirPinTemporal()
        vm.confirmar()
        assertEquals("482915", vm.estado.value.pinTemporal)

        vm.pinMostrado()
        assertNull(vm.estado.value.pinTemporal)
    }

    @Test
    fun cancelarNoHaceNada() {
        coEvery { cuentas.obtenerCuenta("OP-003") } returns cuenta("OP-003", Perfil.OPERADOR, EstadoCuenta.PENDIENTE)
        val vm = editar("OP-003")
        vm.pedirRechazar()
        vm.cancelarConfirmacion()

        assertNull(vm.estado.value.confirmar)
        coVerify(exactly = 0) { cuentas.rechazarSolicitud(any()) }
    }

    @Test
    fun errorDelServidorAlGuardarMuestraUnAviso() {
        coEvery { cuentas.obtenerCuenta("OP-001") } returns cuenta("OP-001", Perfil.OPERADOR, EstadoCuenta.ACTIVO, listOf("T-ST-1"))
        coEvery { cuentas.actualizarCuenta(any(), any(), any(), any()) } throws ReglaNegocioException("UBICACION_INVALIDA", "x")
        val vm = editar("OP-001")

        vm.guardar()

        assertEquals(MensajeCuenta.ERROR_SERVIDOR, vm.estado.value.mensaje)
        assertFalse(vm.estado.value.enviando)
    }
}
