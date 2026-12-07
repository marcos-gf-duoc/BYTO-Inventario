package com.byto.inventario.domain

import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.Perfil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionCuentaTest {

    @Test
    fun operadorActivoNecesitaAlMenosUnaTienda() {
        assertEquals(ErrorCuenta.TIENDAS_OBLIGATORIAS, ValidacionCuenta.validar(Perfil.OPERADOR, EstadoCuenta.ACTIVO, emptySet(), null))
        assertNull(ValidacionCuenta.validar(Perfil.OPERADOR, EstadoCuenta.ACTIVO, setOf("T-CC-1"), null))
    }

    @Test
    fun encargadoActivoNecesitaSuBodega() {
        assertEquals(ErrorCuenta.BODEGA_OBLIGATORIA, ValidacionCuenta.validar(Perfil.ENCARGADO_BODEGA, EstadoCuenta.ACTIVO, emptySet(), null))
        assertNull(ValidacionCuenta.validar(Perfil.ENCARGADO_BODEGA, EstadoCuenta.ACTIVO, emptySet(), "B-CC-1"))
    }

    @Test
    fun desactivarNoExigeUbicaciones() {
        assertNull(ValidacionCuenta.validar(Perfil.OPERADOR, EstadoCuenta.INACTIVO, emptySet(), null))
    }

    @Test
    fun elGerenteNoLlevaUbicaciones() {
        assertNull(ValidacionCuenta.validar(Perfil.GERENTE, EstadoCuenta.ACTIVO, emptySet(), null))
    }
}
