package com.byto.inventario.ui.screens.cuenta

import androidx.lifecycle.SavedStateHandle
import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.Usuario
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErrorCampo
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

/** Registro (P21), recuperación (P22), perfil (P23) y cambio de PIN (P24), con MockK. */
@OptIn(ExperimentalCoroutinesApi::class)
class CuentaPropiaViewModelsTest {

    private val cuentas: CuentasRepository = mockk(relaxUnitFun = true)
    private lateinit var sesion: SesionRepository
    private val operador = Usuario("OP-001", "Operario Santiago", Perfil.OPERADOR, listOf("T-ST-1"))

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        sesion = SesionRepository()
    }

    @After
    fun limpiar() = Dispatchers.resetMain()

    // ---------- P21 Registro ----------

    @Test
    fun registroRecienAbiertoNoMuestraErrores() {
        val vm = RegistroViewModel(cuentas)
        assertFalse(vm.estado.value.errores.hayErrores)
    }

    @Test
    fun registroIncompletoMuestraErroresYNoEnvia() {
        val vm = RegistroViewModel(cuentas)
        vm.enviar()
        assertEquals(ErrorCampo.OBLIGATORIO, vm.estado.value.errores.perfil)
        assertEquals(ErrorCampo.OBLIGATORIO, vm.estado.value.errores.etiqueta)
        coVerify(exactly = 0) { cuentas.registrar(any(), any(), any(), any()) }
    }

    @Test
    fun elPinDebilSeAvisaMientrasSeEscribe() {
        val vm = RegistroViewModel(cuentas)
        vm.cambiarPin("111111")
        assertEquals(ErrorCampo.PIN_DEBIL, vm.estado.value.errores.pin)
    }

    @Test
    fun registroCorrectoMuestraElIdAsignadoYBorraLosPin() {
        coEvery { cuentas.registrar(Perfil.ENCARGADO_BODEGA, "Encargado Norte", "482915", "482915") } returns
            Cuenta("EB-002", "Encargado Norte", Perfil.ENCARGADO_BODEGA, EstadoCuenta.PENDIENTE, emptyList(), emptyList(), false, false)
        val vm = RegistroViewModel(cuentas)
        vm.elegirPerfil(Perfil.ENCARGADO_BODEGA)
        vm.cambiarEtiqueta("Encargado Norte")
        vm.cambiarPin("482915")
        vm.cambiarConfirmacion("482915")

        vm.enviar()

        assertEquals("EB-002", vm.estado.value.idAsignado)
        assertEquals("", vm.estado.value.pin)
    }

    @Test
    fun registroRechazadoPorElBackendMarcaElCampo() {
        coEvery { cuentas.registrar(any(), any(), any(), any()) } throws ReglaNegocioException("PIN_DEBIL", "x")
        val vm = RegistroViewModel(cuentas).apply {
            elegirPerfil(Perfil.OPERADOR); cambiarEtiqueta("Operario"); cambiarPin("482915"); cambiarConfirmacion("482915")
        }
        vm.enviar()
        assertEquals(ErrorCampo.PIN_DEBIL, vm.estado.value.errores.pin)
    }

    // ---------- P22 Recuperar PIN ----------

    @Test
    fun recuperacionExigeElIdYLuegoConfirma() {
        val vm = RecuperarPinViewModel(cuentas)
        vm.enviar()
        assertEquals(ErrorCampo.OBLIGATORIO, vm.estado.value.error)

        vm.cambiarUsuarioId(" op-001 ")
        vm.enviar()

        coVerify { cuentas.solicitarRecuperacion("OP-001") }
        assertTrue(vm.estado.value.enviada)
    }

    @Test
    fun recuperacionSinConexionPideP16() {
        coEvery { cuentas.solicitarRecuperacion(any()) } throws SinConexionException()
        val vm = RecuperarPinViewModel(cuentas).apply { cambiarUsuarioId("OP-001") }
        vm.enviar()
        assertTrue(vm.estado.value.irASinConexion)
    }

    // ---------- P23 Perfil ----------

    @Test
    fun perfilGuardaLaNuevaDescripcionYActualizaLaSesion() {
        sesion.iniciarSesion(operador)
        coEvery { cuentas.editarEtiqueta("Operario Santiago Centro") } returns operador.copy(etiqueta = "Operario Santiago Centro")
        val vm = PerfilViewModel(cuentas, sesion)

        vm.cambiarEtiqueta("Operario Santiago Centro")
        vm.guardar()

        assertEquals(MensajePerfil.GUARDADO, vm.estado.value.mensaje)
        assertEquals("Operario Santiago Centro", sesion.usuarioActivo.value?.etiqueta)
    }

    @Test
    fun perfilNoGuardaUnaDescripcionCorta() {
        sesion.iniciarSesion(operador)
        val vm = PerfilViewModel(cuentas, sesion)
        vm.cambiarEtiqueta("ab")
        vm.guardar()
        assertEquals(ErrorCampo.ETIQUETA_CORTA, vm.estado.value.error)
        coVerify(exactly = 0) { cuentas.editarEtiqueta(any()) }
    }

    @Test
    fun perfilSinSesionVuelveAlLogin() {
        assertTrue(PerfilViewModel(cuentas, sesion).estado.value.sinSesion)
    }

    // ---------- P24 Cambiar PIN ----------

    private fun cambiarPin(obligatorio: Boolean) =
        CambiarPinViewModel(cuentas, sesion, SavedStateHandle(mapOf(Pantalla.ARG_OBLIGATORIO to obligatorio.toString())))

    @Test
    fun cambioObligatorioQuitaLaMarcaDePinTemporal() {
        sesion.iniciarSesion(operador.copy(debeCambiarPin = true))
        coEvery { cuentas.cambiarPin("617849", "590374", "590374") } returns operador
        val vm = cambiarPin(obligatorio = true)
        assertTrue(vm.estado.value.obligatorio)

        vm.cambiarActual("617849"); vm.cambiarNuevo("590374"); vm.cambiarConfirmacion("590374")
        vm.guardar()

        assertTrue(vm.estado.value.listo)
        assertFalse(sesion.usuarioActivo.value!!.debeCambiarPin)
        assertEquals("", vm.estado.value.nuevo)
    }

    @Test
    fun pinActualIncorrectoSeMarcaEnSuCampo() {
        sesion.iniciarSesion(operador)
        coEvery { cuentas.cambiarPin(any(), any(), any()) } throws ReglaNegocioException("PIN_INCORRECTO", "x")
        val vm = cambiarPin(obligatorio = false)
        vm.cambiarActual("000000"); vm.cambiarNuevo("590374"); vm.cambiarConfirmacion("590374")

        vm.guardar()

        assertEquals(ErrorCampo.PIN_INCORRECTO, vm.estado.value.errores.actual)
        assertFalse(vm.estado.value.listo)
    }

    @Test
    fun confirmacionDistintaNoSeEnvia() {
        sesion.iniciarSesion(operador)
        val vm = cambiarPin(obligatorio = false)
        vm.cambiarActual("482915"); vm.cambiarNuevo("590374"); vm.cambiarConfirmacion("590375")
        vm.guardar()
        assertEquals(ErrorCampo.PIN_NO_COINCIDE, vm.estado.value.errores.confirmacion)
        coVerify(exactly = 0) { cuentas.cambiarPin(any(), any(), any()) }
        assertNull(vm.estado.value.errores.nuevo)
    }
}
