package com.byto.inventario.domain

import com.byto.inventario.data.model.Perfil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionFormulariosCuentaTest {

    private val v = ValidacionFormulariosCuenta

    @Test
    fun reconoceLosPinDebiles() {
        listOf("111111", "000000", "123456", "456789", "654321", "987654").forEach { assertTrue(it, v.esPinDebil(it)) }
        listOf("482915", "112233", "135790", "120934").forEach { assertFalse(it, v.esPinDebil(it)) }
    }

    @Test
    fun registroValidaCadaCampoPorSeparado() {
        val errores = v.validarRegistro(perfil = null, etiqueta = " ab ", pin = "1234", confirmacion = "")
        assertEquals(ErrorCampo.OBLIGATORIO, errores.perfil)
        assertEquals(ErrorCampo.ETIQUETA_CORTA, errores.etiqueta)
        assertEquals(ErrorCampo.PIN_INCOMPLETO, errores.pin)
        assertEquals(ErrorCampo.OBLIGATORIO, errores.confirmacion)
    }

    @Test
    fun registroCorrectoNoTieneErrores() {
        assertFalse(v.validarRegistro(Perfil.OPERADOR, "Operario Norte", "482915", "482915").hayErrores)
    }

    @Test
    fun registroRechazaAdministradorPinDebilYConfirmacionDistinta() {
        val errores = v.validarRegistro(Perfil.ADMINISTRADOR, "Admin nuevo", "123456", "482915")
        assertEquals(ErrorCampo.PERFIL_NO_PERMITIDO, errores.perfil)
        assertEquals(ErrorCampo.PIN_DEBIL, errores.pin)
        assertEquals(ErrorCampo.PIN_NO_COINCIDE, errores.confirmacion)
    }

    @Test
    fun etiquetaEntre3y40Caracteres() {
        assertEquals(ErrorCampo.OBLIGATORIO, v.validarEtiqueta("   "))
        assertEquals(ErrorCampo.ETIQUETA_LARGA, v.validarEtiqueta("x".repeat(41)))
        assertNull(v.validarEtiqueta("Bodega Norte"))
    }

    @Test
    fun cambioDePinNoPuedeRepetirElActual() {
        val errores = v.validarCambioPin(actual = "482915", nuevo = "482915", confirmacion = "482915")
        assertEquals(ErrorCampo.PIN_REPETIDO, errores.nuevo)
        assertFalse(v.validarCambioPin("482915", "590374", "590374").hayErrores)
    }

    @Test
    fun losRechazosDelBackendVanAlCampoQueCorresponde() {
        assertEquals("actual" to ErrorCampo.PIN_INCORRECTO, v.desdeRechazo("PIN_INCORRECTO"))
        assertEquals("pin" to ErrorCampo.PIN_DEBIL, v.desdeRechazo("PIN_DEBIL"))
        assertNull(v.desdeRechazo("ERROR_INTERNO"))
    }

    @Test
    fun elLoginTraduceLasCuentasPendientesEInactivas() {
        assertEquals(ErrorLogin.CUENTA_PENDIENTE, ValidacionLogin.desdeRechazo("CUENTA_PENDIENTE")?.usuario)
        assertEquals(ErrorLogin.CUENTA_INACTIVA, ValidacionLogin.desdeRechazo("CUENTA_INACTIVA")?.usuario)
    }
}
