package com.byto.inventario.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.OrigenDatos
import kotlinx.coroutines.launch
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.data.model.Usuario
import com.byto.inventario.data.repository.SesionRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * ViewModel de la "carcasa" de la app (barras y navegación). Les entrega a las
 * barras el usuario y la ubicación activos, sin que los Composables toquen el repositorio.
 *
 * @param origenDatos dice si se muestra la copia local (aviso "sin conexión").
 */
class SesionViewModel(
    private val sesionRepository: SesionRepository,
    private val repositorio: InventarioRepository,
    origenDatos: OrigenDatos
) : ViewModel() {

    val usuarioActivo: StateFlow<Usuario?> = sesionRepository.usuarioActivo
    val ubicacionActiva: StateFlow<Ubicacion?> = sesionRepository.ubicacionActiva
    val usandoCopiaLocal: StateFlow<Boolean> = origenDatos.usandoCopiaLocal

    /**
     * Olvida la sesión de inmediato (la pantalla vuelve al login sin esperar) y, en segundo
     * plano, avisa al backend para que el token deje de servir y borra la copia local.
     */
    fun cerrarSesion() {
        sesionRepository.cerrarSesion()
        viewModelScope.launch { repositorio.cerrarSesion() }
    }
}
