package com.byto.inventario.ui.navigation

import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.OrigenDatos
import com.byto.inventario.ui.ReglaCorrutinas
import com.byto.inventario.ui.sesionDe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Rutas de Navigation Compose y el ViewModel de la "carcasa" (barras y sesión). */
class NavegacionTest {

    @get:Rule
    val corrutinas = ReglaCorrutinas()

    @Test
    fun cadaPerfilTieneSuInicio() {
        assertEquals(Pantalla.INICIO_OPERADOR, Pantalla.inicioDe(Perfil.OPERADOR))
        assertEquals(Pantalla.INICIO_ENCARGADO, Pantalla.inicioDe(Perfil.ENCARGADO_BODEGA))
        assertEquals(Pantalla.INICIO_GERENTE, Pantalla.inicioDe(Perfil.GERENTE))
        assertEquals(Pantalla.INICIO_ADMINISTRADOR, Pantalla.inicioDe(Perfil.ADMINISTRADOR))
        assertEquals(Pantalla.LOGIN, Pantalla.inicioDe(null))
    }

    @Test
    fun lasRutasConArgumentosSeArmanBien() {
        assertEquals("inventario", Pantalla.rutaInventario())
        assertEquals("inventario?estado=BAJO", Pantalla.rutaInventario(EstadoStock.BAJO))
        assertEquals("detalle_producto/DE-03", Pantalla.rutaDetalle("DE-03"))
        assertEquals("registrar_movimiento/DE-03", Pantalla.rutaRegistrar("DE-03"))
        assertEquals(
            "confirmacion_movimiento/MOV-0007?generadas=ALE-0008,ALE-0009&actualizadas=&cerradas=ALE-0001",
            Pantalla.rutaConfirmacion("MOV-0007", listOf("ALE-0008", "ALE-0009"), emptyList(), listOf("ALE-0001"))
        )
        assertEquals("gestion_usuarios?filtro=PENDIENTES", Pantalla.rutaGestionUsuarios(FiltroCuentas.PENDIENTES))
        assertEquals("editar_cuenta/OP-003", Pantalla.rutaEditarCuenta("OP-003"))
        assertEquals("cambiar_pin?obligatorio=true", Pantalla.rutaCambiarPin(true))
    }

    @Test
    fun seReconoceLaPantallaPorSuPatron() {
        assertEquals(Pantalla.DETALLE_PRODUCTO, Pantalla.desdeRuta("detalle_producto/{codigoInterno}"))
        assertNull(Pantalla.desdeRuta("no_existe"))
        assertTrue(Pantalla.INICIO_ADMINISTRADOR in Pantalla.sinFlechaVolver)
        assertTrue(Pantalla.CAMBIAR_PIN in Pantalla.sinBarras)
    }

    @Test
    fun cerrarSesionOlvidaElUsuarioYAvisaAlRepositorio() {
        val repositorio: InventarioRepository = mockk(relaxUnitFun = true)
        val origen: OrigenDatos = mockk { every { usandoCopiaLocal } returns MutableStateFlow(true) }
        val sesion = sesionDe("OP-001", "T-ST-1")
        val vm = SesionViewModel(sesion, repositorio, origen)
        assertEquals("OP-001", vm.usuarioActivo.value?.id)
        assertTrue(vm.usandoCopiaLocal.value)

        vm.cerrarSesion()

        assertNull(vm.usuarioActivo.value)
        assertNull(vm.ubicacionActiva.value)
        coVerify { repositorio.cerrarSesion() }
    }
}
