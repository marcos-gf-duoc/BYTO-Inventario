package com.byto.inventario.ui.screens

import androidx.lifecycle.SavedStateHandle
import com.byto.inventario.data.repository.FeriadosRepository
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.ui.navigation.Pantalla
import com.byto.inventario.ui.screens.detalle.DetalleProductoViewModel
import com.byto.inventario.ui.screens.inicio.InicioEncargadoViewModel
import com.byto.inventario.ui.screens.inicio.InicioGerenteViewModel
import com.byto.inventario.ui.screens.inicio.InicioOperadorViewModel
import com.byto.inventario.ui.screens.movimiento.ConfirmacionViewModel
import com.byto.inventario.ui.sesionDe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Prueba de regresión: los ViewModels que piden datos en paralelo (async) deben atrapar el
 * error de cualquiera de los pedidos. runTest falla si queda una excepción sin manejar, que
 * en el teléfono habría cerrado la app (por ejemplo, al abrir el inicio sin conexión).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ErroresEnParaleloTest {

    private val despachador = StandardTestDispatcher()

    /** Todo falla con "sin conexión" y sin copia guardada. */
    private val sinRed: InventarioRepository = mockk {
        coEvery { obtenerExistencias(any(), any(), any()) } throws SinConexionException()
        coEvery { obtenerExistencia(any(), any()) } throws SinConexionException()
        coEvery { obtenerAlertas(any(), any(), any()) } throws SinConexionException()
        coEvery { obtenerUbicaciones(any()) } throws SinConexionException()
        coEvery { obtenerMovimientos(any()) } throws SinConexionException()
        coEvery { obtenerTablero() } throws SinConexionException()
    }
    private val feriados: FeriadosRepository = mockk { coEvery { proximoFeriado(any()) } returns null }

    @Before
    fun preparar() = Dispatchers.setMain(despachador)

    @After
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun losIniciosYElDetalleManejanLaFallaDeUnPedidoEnParalelo() = runTest(despachador) {
        val operador = InicioOperadorViewModel(sinRed, sesionDe("OP-001", "T-ST-1"))
        val encargado = InicioEncargadoViewModel(sinRed, sesionDe("EB-001", "B-ST-1"), feriados)
        val gerente = InicioGerenteViewModel(sinRed, sesionDe("GE-001", "T-ST-1"), feriados)
        val detalle = DetalleProductoViewModel(sinRed, sesionDe("OP-001", "T-ST-1"), SavedStateHandle(mapOf(Pantalla.ARG_CODIGO_INTERNO to "DE-03")))
        val confirmacion = ConfirmacionViewModel(sinRed, sesionDe("OP-001", "T-ST-1"), SavedStateHandle(mapOf(Pantalla.ARG_MOVIMIENTO_ID to "MOV-0001")))

        advanceUntilIdle()

        assertTrue(operador.estado.value.irASinConexion)
        assertTrue(encargado.estado.value.irASinConexion)
        assertTrue(gerente.estado.value.irASinConexion)
        assertTrue(detalle.estado.value.irASinConexion)
        assertTrue(confirmacion.estado.value.irASinConexion)
    }
}
