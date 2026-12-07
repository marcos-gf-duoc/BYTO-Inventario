package com.byto.ms.inventario.regla;

import com.byto.ms.inventario.modelo.Enums.EstadoStock;
import com.byto.ms.inventario.modelo.Enums.TipoMovimiento;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Pruebas de las reglas puras: no necesitan Spring ni base de datos. */
class ReglaMovimientoTest {

    @Test
    void laFabricaEntregaLaSubclaseDeCadaTipo() {
        assertInstanceOf(ReglaMovimiento.Entrada.class, ReglaMovimiento.para(TipoMovimiento.ENTRADA));
        assertInstanceOf(ReglaMovimiento.Salida.class, ReglaMovimiento.para(TipoMovimiento.SALIDA));
        assertInstanceOf(ReglaMovimiento.Ajuste.class, ReglaMovimiento.para(TipoMovimiento.AJUSTE));
        assertInstanceOf(ReglaMovimiento.Conteo.class, ReglaMovimiento.para(TipoMovimiento.CONTEO));
    }

    @Test
    void cadaTipoCalculaElStockASuManera() {
        assertEquals(15, ReglaMovimiento.para(TipoMovimiento.ENTRADA).stockResultante(10, 5));
        assertEquals(5, ReglaMovimiento.para(TipoMovimiento.SALIDA).stockResultante(10, 5));
        assertEquals(8, ReglaMovimiento.para(TipoMovimiento.AJUSTE).stockResultante(10, -2));
        assertEquals(6, ReglaMovimiento.para(TipoMovimiento.CONTEO).stockResultante(10, 6));
    }

    @Test
    void entradaYSalidaExigenCantidadPositiva() {
        assertEquals("CANTIDAD_INVALIDA", ReglaMovimiento.para(TipoMovimiento.ENTRADA).validar(10, 0, null, null));
        assertEquals("CANTIDAD_INVALIDA", ReglaMovimiento.para(TipoMovimiento.SALIDA).validar(10, -1, null, null));
    }

    @Test
    void salidaNoPuedeSuperarElStock() {
        assertEquals("STOCK_INSUFICIENTE", ReglaMovimiento.para(TipoMovimiento.SALIDA).validar(3, 4, null, null));
        assertNull(ReglaMovimiento.para(TipoMovimiento.SALIDA).validar(3, 3, null, null));
    }

    @Test
    void ajusteExigeMotivoYNoDejaStockNegativo() {
        ReglaMovimiento ajuste = ReglaMovimiento.para(TipoMovimiento.AJUSTE);
        assertEquals("CANTIDAD_INVALIDA", ajuste.validar(5, 0, "Merma", null));
        assertEquals("MOTIVO_OBLIGATORIO", ajuste.validar(5, -2, "  ", null));
        assertEquals("STOCK_NEGATIVO", ajuste.validar(5, -6, "Merma", null));
        assertNull(ajuste.validar(5, -5, "Merma", null));
    }

    @Test
    void conteoAceptaCero() {
        assertNull(ReglaMovimiento.para(TipoMovimiento.CONTEO).validar(5, 0, null, null));
        assertEquals("CANTIDAD_INVALIDA", ReglaMovimiento.para(TipoMovimiento.CONTEO).validar(5, -1, null, null));
    }

    @Test
    void observacionDeMasDe200CaracteresNoSirve() {
        assertEquals("OBSERVACION_MUY_LARGA",
                ReglaMovimiento.para(TipoMovimiento.ENTRADA).validar(5, 1, null, "x".repeat(201)));
    }

    @Test
    void umbralesDeStock() {
        assertEquals(EstadoStock.NORMAL, ReglasStock.estadoDe(10));
        assertEquals(EstadoStock.BAJO, ReglasStock.estadoDe(9));
        assertEquals(EstadoStock.BAJO, ReglasStock.estadoDe(5));
        assertEquals(EstadoStock.CRITICO, ReglasStock.estadoDe(4));
        assertEquals(EstadoStock.CRITICO, ReglasStock.estadoDe(1));
        assertEquals(EstadoStock.SIN_STOCK, ReglasStock.estadoDe(0));
    }
}
