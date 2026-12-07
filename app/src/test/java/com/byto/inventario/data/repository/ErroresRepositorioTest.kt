package com.byto.inventario.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La jerarquía de errores: cada subclase sugiere su propia acción (polimorfismo). */
class ErroresRepositorioTest {

    /** Recibe la clase base: no sabe qué subclase le llega. */
    private fun accionDe(error: ErrorByto): AccionSugerida = error.accion

    @Test
    fun cadaErrorSugiereSuAccion() {
        assertEquals(AccionSugerida.REINTENTAR, accionDe(SinConexionException()))
        assertEquals(AccionSugerida.REVISAR_DATOS, accionDe(ReglaNegocioException("STOCK_INSUFICIENTE", "x")))
        assertEquals(AccionSugerida.VOLVER_AL_LOGIN, accionDe(SesionInvalidaException("SESION_EXPIRADA", "x")))
        assertEquals(AccionSugerida.REVISAR_DATOS, accionDe(SinPermisoException("SIN_PERMISO", "x")))
    }

    @Test
    fun lasSubclasesSiguenSiendoReglaNegocio() {
        // Por herencia, los ViewModels que atrapan ReglaNegocioException también las atrapan.
        val errores: List<Exception> = listOf(SesionInvalidaException("SIN_SESION", "x"), SinPermisoException("SIN_PERMISO", "x"))
        assertTrue(errores.all { it is ReglaNegocioException })
    }
}
