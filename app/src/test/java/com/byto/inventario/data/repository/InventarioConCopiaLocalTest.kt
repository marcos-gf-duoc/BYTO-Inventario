package com.byto.inventario.data.repository

import com.byto.inventario.data.local.LocalInventarioRepository
import com.byto.inventario.data.model.NuevoMovimiento
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoMovimiento
import com.byto.inventario.data.model.TipoUbicacion
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.data.model.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Cuándo se usa el backend y cuándo la copia local. Ambos se reemplazan por mocks (MockK):
 * - "remoto" es la interfaz InventarioRepository.
 * - "copia" es la clase LocalInventarioRepository (MockK también puede simular clases).
 */
class InventarioConCopiaLocalTest {

    private val remoto: InventarioRepository = mockk(relaxUnitFun = true)
    private val copia: LocalInventarioRepository = mockk(relaxUnitFun = true)
    private lateinit var repositorio: InventarioConCopiaLocal

    private val tienda = Ubicacion("T-ST-1", "BYTO Santiago Centro", TipoUbicacion.TIENDA, "B-ST-1", true)

    @Before
    fun preparar() {
        repositorio = InventarioConCopiaLocal(remoto, copia)
    }

    @Test
    fun conConexionUsaElBackendYGuardaUnaCopia() = runTest {
        coEvery { remoto.obtenerUbicaciones("OP-001") } returns listOf(tienda)

        val lista = repositorio.obtenerUbicaciones("OP-001")

        assertEquals(listOf(tienda), lista)
        assertFalse(repositorio.usandoCopiaLocal.value)
        coVerify { copia.guardarUbicaciones(listOf(tienda)) }
    }

    @Test
    fun sinConexionUsaLaCopiaYLoAvisa() = runTest {
        coEvery { remoto.obtenerUbicaciones(any()) } throws SinConexionException()
        coEvery { copia.ubicacionesGuardadas() } returns listOf(tienda)

        val lista = repositorio.obtenerUbicaciones("OP-001")

        assertEquals(listOf(tienda), lista)
        assertTrue(repositorio.usandoCopiaLocal.value)
    }

    @Test
    fun sinConexionYSinCopiaEsSinConexion() = runTest {
        coEvery { remoto.obtenerUbicaciones(any()) } throws SinConexionException()
        coEvery { copia.ubicacionesGuardadas() } returns emptyList()

        assertThrows(SinConexionException::class.java) { runBlocking { repositorio.obtenerUbicaciones("OP-001") } }
    }

    @Test
    fun siLaCopiaNoTieneElDatoEsSinConexion() = runTest {
        coEvery { remoto.obtenerExistencia(any(), any()) } throws SinConexionException()
        coEvery { copia.obtenerExistencia(any(), any()) } throws ReglaNegocioException("NO_ENCONTRADO", "x")

        assertThrows(SinConexionException::class.java) { runBlocking { repositorio.obtenerExistencia("T-ST-1", "DE-03") } }
    }

    @Test
    fun unErrorDeNegocioDelBackendNoSeTapaConLaCopia() = runTest {
        coEvery { remoto.obtenerExistencias(any(), any(), any()) } throws ReglaNegocioException("SIN_PERMISO", "x")

        val error = assertThrows(ReglaNegocioException::class.java) {
            runBlocking { repositorio.obtenerExistencias("T-LS-1") }
        }
        assertEquals("SIN_PERMISO", error.codigo)
    }

    @Test
    fun lasEscriturasExigenConexion() = runTest {
        repositorio.sinConexion = true
        assertThrows(SinConexionException::class.java) {
            runBlocking { repositorio.registrarMovimiento(NuevoMovimiento(TipoMovimiento.ENTRADA, "T-ST-1", "DE-03", 1, "OP-001")) }
        }
        coVerify(exactly = 0) { remoto.registrarMovimiento(any()) }
    }

    @Test
    fun elInterruptorDeLaDemoFuerzaLaCopia() = runTest {
        repositorio.sinConexion = true
        coEvery { copia.ubicacionesGuardadas() } returns listOf(tienda)

        repositorio.obtenerUbicaciones("OP-001")

        coVerify(exactly = 0) { remoto.obtenerUbicaciones(any()) }
        assertTrue(repositorio.usandoCopiaLocal.value)
    }

    @Test
    fun alIniciarYCerrarSesionSeBorraLaCopia() = runTest {
        coEvery { remoto.autenticar("OP-001", "123456") } returns Usuario("OP-001", "Operario", Perfil.OPERADOR, listOf("T-ST-1"))

        repositorio.autenticar("OP-001", "123456")
        repositorio.cerrarSesion()

        coVerify(exactly = 2) { copia.vaciar() }
        coVerify { remoto.cerrarSesion() }
    }

    @Test
    fun sesionVencidaBorraLaCopiaYAvisaParaCerrarSesion() = runTest {
        var avisos = 0
        val conAviso = InventarioConCopiaLocal(remoto, copia) { avisos++ }
        coEvery { remoto.obtenerTablero() } throws SesionInvalidaException("SESION_EXPIRADA", "x")

        assertThrows(SesionInvalidaException::class.java) { runBlocking { conAviso.obtenerTablero() } }

        assertEquals(1, avisos)
        coVerify { copia.vaciar() }
    }

    @Test
    fun otrosErroresNoCierranLaSesion() = runTest {
        var avisos = 0
        val conAviso = InventarioConCopiaLocal(remoto, copia) { avisos++ }
        coEvery { remoto.obtenerTablero() } throws SinPermisoException("SIN_PERMISO", "x")

        assertThrows(SinPermisoException::class.java) { runBlocking { conAviso.obtenerTablero() } }

        assertEquals(0, avisos)
    }
}
