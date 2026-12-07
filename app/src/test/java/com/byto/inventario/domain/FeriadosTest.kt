package com.byto.inventario.domain

import com.byto.inventario.data.model.Feriado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FeriadosTest {

    private val navidad = Feriado(LocalDate.of(2026, 12, 25), "Navidad")
    private val inmaculada = Feriado(LocalDate.of(2026, 12, 8), "Inmaculada Concepción")
    private val anioNuevo = Feriado(LocalDate.of(2026, 1, 1), "Año Nuevo")
    private val lista = listOf(navidad, anioNuevo, inmaculada) // desordenada a propósito

    @Test
    fun eligeElPrimeroDesdeHoyAunqueLaListaVengaDesordenada() {
        assertEquals(inmaculada, Feriados.proximo(lista, LocalDate.of(2026, 12, 7)))
    }

    @Test
    fun siHoyEsFeriadoEsEseConCeroDias() {
        val hoy = LocalDate.of(2026, 12, 8)
        assertEquals(inmaculada, Feriados.proximo(lista, hoy))
        assertEquals(0L, Feriados.diasHasta(inmaculada, hoy))
    }

    @Test
    fun despuesDelUltimoNoQuedaNinguno() {
        assertNull(Feriados.proximo(lista, LocalDate.of(2026, 12, 26)))
    }

    @Test
    fun avisaConSieteDiasOMenos() {
        assertTrue(Feriados.esCercano(0))
        assertTrue(Feriados.esCercano(7))
        assertFalse(Feriados.esCercano(8))
    }
}
