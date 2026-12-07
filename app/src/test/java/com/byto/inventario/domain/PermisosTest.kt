package com.byto.inventario.domain

import com.byto.inventario.data.fake.DatosSinteticos
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.Usuario
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de quién puede registrar movimientos, con los usuarios y ubicaciones
 * sintéticos reales (los mismos que usa la app). Deciden si P07 y P08 muestran "Registrar".
 */
class PermisosTest {

    private fun usuario(id: String) = DatosSinteticos.usuarios.first { it.id == id }
    private fun ubicacion(id: String) = DatosSinteticos.ubicaciones.first { it.id == id }

    @Test
    fun operadorRegistraEnSuTienda() {
        assertTrue(Permisos.puedeRegistrarMovimientos(usuario("OP-001"), ubicacion("T-ST-1")))
    }

    @Test
    fun operadorNoRegistraEnTiendaAjena() {
        assertFalse(Permisos.puedeRegistrarMovimientos(usuario("OP-001"), ubicacion("T-LS-1")))
    }

    @Test
    fun encargadoNoRegistraNiEnSuBodegaNiEnTiendasDeConsulta() {
        assertFalse(Permisos.puedeRegistrarMovimientos(usuario("EB-001"), ubicacion("B-ST-1")))
        assertFalse(Permisos.puedeRegistrarMovimientos(usuario("EB-001"), ubicacion("T-ST-1")))
    }

    @Test
    fun gerenteNoRegistra() {
        assertFalse(Permisos.puedeRegistrarMovimientos(usuario("GE-001"), ubicacion("T-ST-1")))
    }

    @Test
    fun sinSesionNoRegistra() {
        assertFalse(Permisos.puedeRegistrarMovimientos(null, ubicacion("T-ST-1")))
    }

    // ---------- Revisar descalces (P11) ----------

    @Test
    fun encargadoYGerenteRevisanDescalces() {
        assertTrue(Permisos.puedeRevisarDescalces(usuario("EB-001")))
        assertTrue(Permisos.puedeRevisarDescalces(usuario("GE-001")))
    }

    // ---------- Administrador (EFT): ubicaciones (P14) y cuentas (P19) ----------

    private val administrador = Usuario("AD-001", "Administrador BYTO", Perfil.ADMINISTRADOR, emptyList())

    @Test
    fun soloElAdministradorAdministraUbicacionesYCuentas() {
        assertTrue(Permisos.puedeAdministrarUbicaciones(administrador))
        assertTrue(Permisos.puedeAdministrarCuentas(administrador))
        // El Gerente gestiona el negocio, no el sistema.
        listOf("GE-001", "EB-001", "OP-001").forEach { id ->
            assertFalse(Permisos.puedeAdministrarUbicaciones(usuario(id)))
            assertFalse(Permisos.puedeAdministrarCuentas(usuario(id)))
        }
        assertFalse(Permisos.puedeAdministrarUbicaciones(null))
    }

    @Test
    fun elAdministradorNoEligeUbicacionNiRegistraMovimientos() {
        assertFalse(Permisos.necesitaElegirUbicacion(administrador))
        assertTrue(Permisos.necesitaElegirUbicacion(usuario("GE-001")))
        assertFalse(Permisos.puedeRegistrarMovimientos(administrador, ubicacion("T-ST-1")))
        assertFalse(Permisos.puedeRevisarDescalces(administrador))
    }

    @Test
    fun operadorYSinSesionNoRevisanDescalces() {
        assertFalse(Permisos.puedeRevisarDescalces(usuario("OP-001")))
        assertFalse(Permisos.puedeRevisarDescalces(null))
    }
}
