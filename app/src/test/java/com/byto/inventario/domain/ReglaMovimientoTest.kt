package com.byto.inventario.domain

import com.byto.inventario.data.model.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** Herencia y polimorfismo de las reglas de movimiento: cada subclase responde a su manera. */
class ReglaMovimientoTest {

    @Test
    fun laFabricaEntregaLaReglaDeCadaTipo() {
        assertSame(ReglaMovimiento.Entrada, ReglaMovimiento.para(TipoMovimiento.ENTRADA))
        assertSame(ReglaMovimiento.Salida, ReglaMovimiento.para(TipoMovimiento.SALIDA))
        assertSame(ReglaMovimiento.Ajuste, ReglaMovimiento.para(TipoMovimiento.AJUSTE))
        assertSame(ReglaMovimiento.Conteo, ReglaMovimiento.para(TipoMovimiento.CONTEO))
    }

    @Test
    fun laMismaLlamadaDaResultadosDistintosSegunLaSubclase() {
        // Polimorfismo: misma función, mismos datos (stock 10, cantidad 4), cuatro resultados.
        val resultados = TipoMovimiento.entries.map { ReglaMovimiento.para(it).stockResultante(10, 4) }
        assertEquals(listOf(14, 6, 14, 4), resultados)
    }

    @Test
    fun cadaSubclaseAplicaSuPropiaValidacion() {
        assertEquals(ErrorValidacion.STOCK_INSUFICIENTE, ReglaMovimiento.Salida.validar(3, 4, null, null))
        assertEquals(ErrorValidacion.MOTIVO_OBLIGATORIO, ReglaMovimiento.Ajuste.validar(3, -1, " ", null))
        assertEquals(ErrorValidacion.STOCK_NEGATIVO, ReglaMovimiento.Ajuste.validar(3, -4, "Merma", null))
        assertNull(ReglaMovimiento.Conteo.validar(3, 0, null, null))
        assertNull(ReglaMovimiento.Entrada.validar(3, 4, null, null))
    }

    @Test
    fun laPlantillaRevisaLaCantidadAntesQueLaReglaPropia() {
        // Salida de 0: el error es la cantidad, aunque 0 no supere el stock.
        assertEquals(ErrorValidacion.CANTIDAD_INVALIDA, ReglaMovimiento.Salida.validar(3, 0, null, null))
        // Ajuste de 0 sin motivo: también la cantidad primero.
        assertEquals(ErrorValidacion.CANTIDAD_INVALIDA, ReglaMovimiento.Ajuste.validar(3, 0, null, null))
    }

    @Test
    fun laObservacionSeRevisaEnTodosLosTipos() {
        val larga = "x".repeat(ReglasInventario.MAX_CARACTERES_OBSERVACION + 1)
        TipoMovimiento.entries.forEach { tipo ->
            val cantidad = if (tipo == TipoMovimiento.AJUSTE) -1 else 1
            assertEquals(
                ErrorValidacion.OBSERVACION_MUY_LARGA,
                ReglaMovimiento.para(tipo).validar(10, cantidad, "Merma", larga)
            )
        }
    }
}
