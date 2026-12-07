package com.byto.inventario.ui.screens.login

import com.byto.inventario.data.fake.FakeCuentaRepository
import com.byto.inventario.data.fake.FakeInventarioRepository
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.domain.ErrorLogin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas del login con correo y contraseña, usando repositorios en memoria
 * (sin servidor ni base de datos).
 *
 * El ViewModel verifica las credenciales en una corrutina; StandardTestDispatcher permite
 * avanzarla a mano con advanceUntilIdle() y revisar el estado después.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val despachador = StandardTestDispatcher()
    private lateinit var cuentas: FakeCuentaRepository
    private lateinit var inventario: FakeInventarioRepository
    private lateinit var sesion: SesionRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(despachador)
        cuentas = FakeCuentaRepository()
        // Cuentas ficticias, solo para estas pruebas.
        cuentas.agregarCuenta("Operaria de prueba", "operador@ejemplo.cl", "clave-op1", Perfil.OPERADOR)
        cuentas.agregarCuenta("Admin de prueba", "admin@ejemplo.cl", "clave-ad1", Perfil.ADMINISTRADOR)
        inventario = FakeInventarioRepository(retardoMs = 0)
        sesion = SesionRepository()
        viewModel = LoginViewModel(cuentas, inventario, sesion, inventario)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun escribir(correo: String, password: String) {
        viewModel.cambiarCorreo(correo)
        viewModel.cambiarPassword(password)
    }

    @Test
    fun formularioRecienAbiertoNoMuestraErrores() {
        assertFalse(viewModel.estado.value.errores.hayErrores)
        assertTrue(viewModel.estado.value.puedeIngresar)
    }

    @Test
    fun ingresarConCamposVaciosMuestraErrorEnCadaCampo() = runTest(despachador) {
        viewModel.ingresar()
        advanceUntilIdle()

        val estado = viewModel.estado.value
        assertEquals(ErrorLogin.CORREO_OBLIGATORIO, estado.errores.correo)
        assertEquals(ErrorLogin.PASSWORD_OBLIGATORIA, estado.errores.password)
        assertFalse(estado.sesionIniciada)
        assertFalse(estado.puedeIngresar)
    }

    @Test
    fun correoInvalidoNoLlamaAlServidor() = runTest(despachador) {
        escribir("operador-sin-arroba", "clave-op1")
        viewModel.ingresar()
        advanceUntilIdle()

        assertEquals(ErrorLogin.CORREO_INVALIDO, viewModel.estado.value.errores.correo)
        assertNull(sesion.usuarioActivo.value)
    }

    @Test
    fun passwordIncorrectaMarcaElCampoPassword() = runTest(despachador) {
        escribir("operador@ejemplo.cl", "otra-clave")
        viewModel.ingresar()
        advanceUntilIdle()

        val estado = viewModel.estado.value
        assertEquals(ErrorLogin.CREDENCIALES_INCORRECTAS, estado.errores.password)
        assertNull(estado.errores.correo)
        assertNull(sesion.usuarioActivo.value)
    }

    @Test
    fun corregirLaPasswordBorraElErrorDelServidor() = runTest(despachador) {
        escribir("operador@ejemplo.cl", "otra-clave")
        viewModel.ingresar()
        advanceUntilIdle()

        viewModel.cambiarPassword("clave-op1")

        assertFalse(viewModel.estado.value.errores.hayErrores)
    }

    @Test
    fun credencialesCorrectasInicianSesionConLasUbicacionesDelPerfil() = runTest(despachador) {
        // Con mayúsculas y espacios: el correo se normaliza antes de enviarlo.
        escribir("  Operador@Ejemplo.cl ", "clave-op1")
        viewModel.ingresar()
        advanceUntilIdle()

        val estado = viewModel.estado.value
        assertTrue(estado.sesionIniciada)
        assertEquals("", estado.password)
        // Usa la asignación de tiendas de OP-001, pero con el nombre de la cuenta.
        val usuario = sesion.usuarioActivo.value
        assertEquals("OP-001", usuario?.id)
        assertEquals("Operaria de prueba", usuario?.etiqueta)
        assertEquals("operador@ejemplo.cl", sesion.cuentaActiva.value?.correo)
    }

    @Test
    fun administradorUsaLasUbicacionesDelGerenteConSuPropioPerfil() = runTest(despachador) {
        escribir("admin@ejemplo.cl", "clave-ad1")
        viewModel.ingresar()
        advanceUntilIdle()

        val usuario = sesion.usuarioActivo.value
        assertEquals("GE-001", usuario?.id)
        assertEquals(Perfil.ADMINISTRADOR, usuario?.perfil)
    }

    @Test
    fun servidorApagadoPideIrAP16() = runTest(despachador) {
        cuentas.sinConexion = true
        escribir("operador@ejemplo.cl", "clave-op1")
        viewModel.ingresar()
        advanceUntilIdle()

        assertTrue(viewModel.estado.value.irASinConexion)
        assertNull(sesion.usuarioActivo.value)
    }

    @Test
    fun interruptorDeLaDemoPideIrAP16YNoIniciaSesion() = runTest(despachador) {
        viewModel.alternarConexionSimulada()
        escribir("operador@ejemplo.cl", "clave-op1")
        viewModel.ingresar()
        advanceUntilIdle()

        val estado = viewModel.estado.value
        assertTrue(estado.irASinConexion)
        assertTrue(estado.conexionSimuladaCortada)
        assertNull(sesion.usuarioActivo.value)
    }

    @Test
    fun avisosDeNavegacionApaganLosEventos() = runTest(despachador) {
        escribir("operador@ejemplo.cl", "clave-op1")
        viewModel.ingresar()
        advanceUntilIdle()
        viewModel.navegacionInicioRealizada()
        assertFalse(viewModel.estado.value.sesionIniciada)

        cuentas.sinConexion = true
        escribir("operador@ejemplo.cl", "clave-op1")
        viewModel.ingresar()
        advanceUntilIdle()
        viewModel.navegacionSinConexionRealizada()
        assertFalse(viewModel.estado.value.irASinConexion)
    }
}
