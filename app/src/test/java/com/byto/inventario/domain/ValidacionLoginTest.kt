package com.byto.inventario.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionLoginTest {

    @Test
    fun camposVaciosMarcanCadaCampoComoObligatorio() {
        val errores = ValidacionLogin.validar(correo = "   ", password = "")
        assertEquals(ErrorLogin.CORREO_OBLIGATORIO, errores.correo)
        assertEquals(ErrorLogin.PASSWORD_OBLIGATORIA, errores.password)
        assertTrue(errores.hayErrores)
    }

    @Test
    fun correoSinArrobaODominioEsInvalido() {
        assertEquals(ErrorLogin.CORREO_INVALIDO, ValidacionLogin.validar("nombre", "secreto1").correo)
        assertEquals(ErrorLogin.CORREO_INVALIDO, ValidacionLogin.validar("nombre@ejemplo", "secreto1").correo)
        assertEquals(ErrorLogin.CORREO_INVALIDO, ValidacionLogin.validar("nom bre@ejemplo.cl", "secreto1").correo)
    }

    @Test
    fun passwordCortaNoEsValida() {
        val errores = ValidacionLogin.validar("nombre@ejemplo.cl", "12345")
        assertNull(errores.correo)
        assertEquals(ErrorLogin.PASSWORD_CORTA, errores.password)
    }

    @Test
    fun correoYPasswordCorrectosNoTienenErrores() {
        assertFalse(ValidacionLogin.validar("nombre@ejemplo.cl", "123456").hayErrores)
        // Los espacios alrededor del correo no lo invalidan: se quitan al normalizar.
        assertFalse(ValidacionLogin.validar("  nombre@ejemplo.cl ", "123456").hayErrores)
    }

    @Test
    fun normalizarCorreoQuitaEspaciosYUsaMinusculas() {
        assertEquals("nombre@ejemplo.cl", ValidacionLogin.normalizarCorreo("  Nombre@Ejemplo.CL "))
    }

    @Test
    fun rechazoDelServidorSeMuestraEnLaPassword() {
        val errores = ValidacionLogin.desdeRechazo("CREDENCIALES_INCORRECTAS")
        assertEquals(ErrorLogin.CREDENCIALES_INCORRECTAS, errores?.password)
        assertNull(errores?.correo)
        assertNull(ValidacionLogin.desdeRechazo("ERROR_SERVIDOR"))
    }
}
