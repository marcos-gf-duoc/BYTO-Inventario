package com.byto.inventario.data.remote

import com.byto.inventario.data.local.FeriadoDao
import com.byto.inventario.data.local.FeriadoEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

/** La API externa y su respaldo en Room se simulan con MockK. */
class RemoteFeriadosRepositoryTest {

    private val api: ApiFeriados = mockk()
    private val dao: FeriadoDao = mockk(relaxUnitFun = true)
    private val repositorio = RemoteFeriadosRepository(api, dao)

    private val feriados2026 = listOf(
        FeriadoDto("2026-12-08", "Inmaculada Concepción", "Immaculate Conception", global = true),
        FeriadoDto("2026-06-07", "Asalto y Toma del Morro de Arica", null, global = false), // regional
        FeriadoDto("2026-12-25", "Navidad", "Christmas Day", global = true)
    )

    @Test
    fun conRespuestaDevuelveElProximoYGuardaSoloLosNacionales() = runTest {
        coEvery { api.feriados(2026) } returns feriados2026

        val proximo = repositorio.proximoFeriado(LocalDate.of(2026, 12, 7))!!

        assertEquals("Inmaculada Concepción", proximo.feriado.nombre)
        assertEquals(1L, proximo.diasFaltantes)
        assertFalse(proximo.desdeCopia)
        coVerify { dao.guardar(listOf(FeriadoEntity("2026-12-08", "Inmaculada Concepción"), FeriadoEntity("2026-12-25", "Navidad"))) }
    }

    @Test
    fun aFinDeAnioPideLosDelAnioSiguiente() = runTest {
        coEvery { api.feriados(2026) } returns feriados2026
        coEvery { api.feriados(2027) } returns listOf(FeriadoDto("2027-01-01", "Año Nuevo", null, true))

        val proximo = repositorio.proximoFeriado(LocalDate.of(2026, 12, 28))!!

        assertEquals("Año Nuevo", proximo.feriado.nombre)
        assertEquals(4L, proximo.diasFaltantes)
    }

    @Test
    fun sinConexionUsaElUltimoDatoGuardado() = runTest {
        coEvery { api.feriados(any()) } throws IOException("sin red")
        coEvery { dao.proximoDesde("2026-12-07") } returns FeriadoEntity("2026-12-08", "Inmaculada Concepción")

        val proximo = repositorio.proximoFeriado(LocalDate.of(2026, 12, 7))!!

        assertTrue(proximo.desdeCopia)
        assertEquals(1L, proximo.diasFaltantes)
    }

    @Test
    fun sinConexionYSinDatoGuardadoEsNull() = runTest {
        coEvery { api.feriados(any()) } throws IOException("sin red")
        coEvery { dao.proximoDesde(any()) } returns null
        assertNull(repositorio.proximoFeriado(LocalDate.of(2026, 12, 7)))
    }

    @Test
    fun unaFechaIlegibleSeDescarta() = runTest {
        coEvery { api.feriados(2026) } returns listOf(FeriadoDto("8 de diciembre", "Mal escrito", null, true)) + feriados2026
        assertEquals("Inmaculada Concepción", repositorio.proximoFeriado(LocalDate.of(2026, 12, 7))?.feriado?.nombre)
    }
}
