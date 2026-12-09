package com.byto.inventario.ui.screens.sinconexion

import androidx.lifecycle.ViewModel
import com.byto.inventario.data.repository.DiagnosticoConexion
import com.byto.inventario.data.repository.FallaConexion
import com.byto.inventario.data.repository.SimuladorConexion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * P16 no carga datos: "Reintentar" solo vuelve a la pantalla anterior, que repite su carga.
 * Este ViewModel maneja el interruptor oculto de la demo y entrega el detalle de la falla
 * (qué microservicio no respondió), para diagnosticar sin abrir el Logcat.
 */
class SinConexionViewModel(
    private val simulador: SimuladorConexion,
    diagnostico: DiagnosticoConexion
) : ViewModel() {

    private val _conexionSimuladaCortada = MutableStateFlow(simulador.sinConexion)
    val conexionSimuladaCortada: StateFlow<Boolean> = _conexionSimuladaCortada.asStateFlow()

    /**
     * La falla que trajo a la persona hasta aquí. Se lee una vez: al reintentar se sale de P16,
     * y si vuelve a fallar se crea una pantalla nueva con el dato actualizado.
     */
    val falla: FallaConexion? = diagnostico.ultimaFalla

    fun alternarConexionSimulada() {
        simulador.sinConexion = !simulador.sinConexion
        _conexionSimuladaCortada.value = simulador.sinConexion
    }
}
