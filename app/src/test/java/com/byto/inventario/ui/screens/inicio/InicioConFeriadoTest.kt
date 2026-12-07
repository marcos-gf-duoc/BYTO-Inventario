package com.byto.inventario.ui.screens.inicio

import com.byto.inventario.data.fake.DatosSinteticos
import com.byto.inventario.data.fake.FakeInventarioRepository
import com.byto.inventario.data.model.Feriado
import com.byto.inventario.data.model.ProximoFeriado
import com.byto.inventario.data.repository.FeriadosRepository
import com.byto.inventario.data.repository.SesionRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Inicios del Encargado (P04) y del Gerente (P05): datos propios desde el repositorio en
 * memoria y la API externa de feriados simulada con MockK.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InicioConFeriadoTest {

    private val feriados: FeriadosRepository = mockk()
    private val inventario = FakeInventarioRepository(retardoMs = 0)
    private lateinit var sesion: SesionRepository

    private val proximo = ProximoFeriado(Feriado(LocalDate.of(2026, 12, 8), "Inmaculada Concepción"), 1, desdeCopia = false)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        sesion = SesionRepository()
    }

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun entrar(id: String) = sesion.iniciarSesion(DatosSinteticos.usuarios.first { it.id == id })

    @Test
    fun elEncargadoVeElProximoFeriadoYSusAlertas() {
        entrar("EB-001")
        coEvery { feriados.proximoFeriado(any()) } returns proximo

        val estado = InicioEncargadoViewModel(inventario, sesion, feriados).estado.value

        assertEquals(proximo, estado.feriado)
        assertFalse(estado.feriadoNoDisponible)
        assertEquals(7, estado.alertasAbiertas) // las 7 alertas iniciales son de Santiago
        assertEquals(1, estado.descalcesPorRevisar)
        assertEquals(1, estado.reposicionesAbiertas)
    }

    @Test
    fun siNoHayDatoDeFeriadosElRestoDelInicioIgualCarga() {
        entrar("GE-001")
        coEvery { feriados.proximoFeriado(any()) } returns null

        val estado = InicioGerenteViewModel(inventario, sesion, feriados).estado.value

        assertNull(estado.feriado)
        assertTrue(estado.feriadoNoDisponible)
        assertFalse(estado.error)
        assertEquals(12, estado.totalUbicaciones)
        assertEquals(7, estado.alertasAbiertas)
    }

    @Test
    fun sinSesionNoSeConsultaNada() {
        val estado = InicioGerenteViewModel(inventario, sesion, feriados).estado.value
        assertTrue(estado.sinSesion)
        assertNull(estado.feriado)
    }
}
