package com.byto.inventario.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de las reglas de los formularios de cuenta (registro, recuperación y perfil).
 * Son las mismas reglas que aplica el backend; aquí se revisa que la app avise antes de enviar.
 */
class ValidacionCuentaTest {

    // ---------- Registro ----------

    @Test
    fun registroConCamposVaciosMarcaCadaCampoComoObligatorio() {
        val errores = ValidacionCuenta.validarRegistro(
            nombre = "   ", correo = "", password = "", confirmacion = ""
        )
        assertEquals(ErrorCuenta.NOMBRE_OBLIGATORIO, errores.nombre)
        assertEquals(ErrorCuenta.CORREO_OBLIGATORIO, errores.correo)
        assertEquals(ErrorCuenta.PASSWORD_OBLIGATORIA, errores.password)
        assertTrue(errores.hayErrores)
    }

    @Test
    fun registroConCorreoSinArrobaODominioEsInvalido() {
        val sinArroba = ValidacionCuenta.validarRegistro("Ana", "ana", "secreto1", "secreto1")
        assertEquals(ErrorCuenta.CORREO_INVALIDO, sinArroba.correo)

        val sinDominio = ValidacionCuenta.validarRegistro("Ana", "ana@ejemplo", "secreto1", "secreto1")
        assertEquals(ErrorCuenta.CORREO_INVALIDO, sinDominio.correo)
    }

    @Test
    fun passwordCortaYPasswordLargaSeDetectan() {
        val corta = ValidacionCuenta.validarRegistro("Ana", "ana@ejemplo.cl", "12345", "12345")
        assertEquals(ErrorCuenta.PASSWORD_CORTA, corta.password)

        // El backend usa BCrypt, que solo considera los primeros 72 caracteres.
        val larga = "a".repeat(ValidacionCuenta.LARGO_MAXIMO_PASSWORD + 1)
        val excedida = ValidacionCuenta.validarRegistro("Ana", "ana@ejemplo.cl", larga, larga)
        assertEquals(ErrorCuenta.PASSWORD_LARGA, excedida.password)
    }

    @Test
    fun confirmacionDistintaSeMarcaEnSuPropioCampo() {
        val errores = ValidacionCuenta.validarRegistro("Ana", "ana@ejemplo.cl", "secreto1", "secreto2")
        assertNull(errores.password)
        assertEquals(ErrorCuenta.CONFIRMACION_DISTINTA, errores.confirmacion)
    }

    @Test
    fun registroCompletoYCorrectoNoTieneErrores() {
        val errores = ValidacionCuenta.validarRegistro("Ana", "ana@ejemplo.cl", "secreto1", "secreto1")
        assertFalse(errores.hayErrores)
    }

    // ---------- Recuperación ----------

    @Test
    fun solicitudSoloRevisaElCorreo() {
        assertEquals(ErrorCuenta.CORREO_OBLIGATORIO, ValidacionCuenta.validarSolicitud("").correo)
        assertFalse(ValidacionCuenta.validarSolicitud("ana@ejemplo.cl").hayErrores)
    }

    @Test
    fun codigoDebeTenerSeisDigitos() {
        assertEquals(ErrorCuenta.CODIGO_OBLIGATORIO, ValidacionCuenta.validarCodigo(""))
        assertEquals(ErrorCuenta.CODIGO_INCOMPLETO, ValidacionCuenta.validarCodigo("123"))
        assertEquals(ErrorCuenta.CODIGO_INCOMPLETO, ValidacionCuenta.validarCodigo("12345a"))
        assertNull(ValidacionCuenta.validarCodigo("123456"))
    }

    @Test
    fun limpiarCodigoDejaSoloDigitosYComoMaximoSeis() {
        assertEquals("123456", ValidacionCuenta.limpiarCodigo("12a34-56789"))
        assertEquals("", ValidacionCuenta.limpiarCodigo("abc"))
    }

    @Test
    fun nuevaPasswordRevisaCodigoPasswordYConfirmacion() {
        val errores = ValidacionCuenta.validarNuevaPassword(
            codigo = "12", password = "123", confirmacion = "456"
        )
        assertEquals(ErrorCuenta.CODIGO_INCOMPLETO, errores.codigo)
        assertEquals(ErrorCuenta.PASSWORD_CORTA, errores.password)
        assertEquals(ErrorCuenta.CONFIRMACION_DISTINTA, errores.confirmacion)

        assertFalse(
            ValidacionCuenta.validarNuevaPassword("123456", "secreto1", "secreto1").hayErrores
        )
    }

    // ---------- Perfil ----------

    @Test
    fun perfilExigeLaPasswordActual() {
        val errores = ValidacionCuenta.validarPerfil(
            nombre = "Ana", passwordActual = "", nueva = "", confirmacion = ""
        )
        assertEquals(ErrorCuenta.PASSWORD_ACTUAL_OBLIGATORIA, errores.passwordActual)
    }

    @Test
    fun perfilSinNuevaPasswordSoloCambiaElNombre() {
        // Dejar vacías la nueva contraseña y su confirmación es válido: no se cambia la clave.
        val errores = ValidacionCuenta.validarPerfil("Ana", "secreto1", nueva = "", confirmacion = "")
        assertFalse(errores.hayErrores)
    }

    @Test
    fun perfilConNuevaPasswordAplicaLasMismasReglas() {
        val corta = ValidacionCuenta.validarPerfil("Ana", "secreto1", nueva = "123", confirmacion = "123")
        assertEquals(ErrorCuenta.PASSWORD_CORTA, corta.password)

        val distinta = ValidacionCuenta.validarPerfil("Ana", "secreto1", "secreto2", "secreto3")
        assertEquals(ErrorCuenta.CONFIRMACION_DISTINTA, distinta.confirmacion)

        assertFalse(ValidacionCuenta.validarPerfil("Ana", "secreto1", "secreto2", "secreto2").hayErrores)
    }

    // ---------- Respuestas del servidor ----------

    @Test
    fun rechazosDelServidorSeMuestranEnElCampoQueCorresponde() {
        assertEquals(
            ErrorCuenta.CORREO_DUPLICADO,
            ValidacionCuenta.desdeRechazo("CORREO_DUPLICADO")?.correo
        )
        assertEquals(
            ErrorCuenta.CORREO_NO_REGISTRADO,
            ValidacionCuenta.desdeRechazo("NO_ENCONTRADO")?.correo
        )
        assertEquals(
            ErrorCuenta.CODIGO_RECHAZADO,
            ValidacionCuenta.desdeRechazo("CODIGO_INVALIDO")?.codigo
        )
        assertEquals(
            ErrorCuenta.PASSWORD_ACTUAL_INCORRECTA,
            ValidacionCuenta.desdeRechazo("CONTRASENA_ACTUAL_INCORRECTA")?.passwordActual
        )
        // Un error que no es de un campo (por ejemplo, 500) no se asigna a ninguno.
        assertNull(ValidacionCuenta.desdeRechazo("ERROR_SERVIDOR"))
    }
}
