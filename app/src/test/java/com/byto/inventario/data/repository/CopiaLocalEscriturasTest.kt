package com.byto.inventario.data.repository

import com.byto.inventario.data.local.LocalInventarioRepository
import com.byto.inventario.data.model.FiltroMovimientos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Resto de InventarioConCopiaLocal: escrituras y lecturas que pasan por la copia. */
class CopiaLocalEscriturasTest {

    private val remoto: InventarioRepository = mockk(relaxed = true)
    private val copia: LocalInventarioRepository = mockk(relaxed = true)
    private val repo = InventarioConCopiaLocal(remoto, copia)

    @Test
    fun lasEscriturasVanAlBackend() = runTest {
        repo.cambiarEstadoUbicacion("T-CC-3", true)
        repo.declararReposicion("T-ST-2", "TE-03", "EB-001", null)
        repo.marcarDescalceRevisado("ALE-0002")
        repo.obtenerOperadores()
        coVerify { remoto.cambiarEstadoUbicacion("T-CC-3", true) }
        coVerify { remoto.declararReposicion("T-ST-2", "TE-03", "EB-001", null) }
        coVerify { remoto.marcarDescalceRevisado("ALE-0002") }
        coVerify { remoto.obtenerOperadores() }
    }

    @Test
    fun lasLecturasConConexionGuardanSuCopia() = runTest {
        repo.obtenerMovimientos(FiltroMovimientos())
        repo.obtenerAlertas()
        repo.obtenerExistencias("T-ST-1")
        repo.obtenerExistencia("T-ST-1", "DE-03")
        repo.buscarProductoPorEan("2000000000084")
        repo.obtenerTablero()
        coVerify { copia.guardarMovimientos(any()) }
        coVerify { copia.guardarAlertas(any()) }
        coVerify(exactly = 2) { copia.guardarExistencias(any()) }
    }

    @Test
    fun sinConexionLasLecturasUsanLaCopia() = runTest {
        repo.sinConexion = true
        coEvery { copia.obtenerExistencias("T-ST-1", null, null) } returns emptyList()
        repo.obtenerMovimientos(FiltroMovimientos())
        repo.obtenerAlertas()
        repo.buscarProductoPorEan("2000000000084")
        repo.obtenerTablero()
        assertTrue(repo.usandoCopiaLocal.value)
        // Inventario vacío en la copia = no hay datos guardados de esa ubicación.
        assertThrows(SinConexionException::class.java) { runBlocking { repo.obtenerExistencias("T-ST-1") } }
        assertThrows(SinConexionException::class.java) { runBlocking { repo.autenticar("OP-001", "123456") } }
    }

    @Test
    fun siFallaGuardarLaCopiaIgualSeEntreganLosDatos() = runTest {
        coEvery { copia.guardarAlertas(any()) } throws IllegalStateException("disco lleno")
        coEvery { remoto.obtenerAlertas() } returns emptyList()
        assertEquals(emptyList<Any>(), repo.obtenerAlertas())
    }
}
