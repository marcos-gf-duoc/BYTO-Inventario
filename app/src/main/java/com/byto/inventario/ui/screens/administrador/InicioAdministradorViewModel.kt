package com.byto.inventario.ui.screens.administrador

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.Permisos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de P18: cuántas cuentas hay en cada situación. */
data class EstadoInicioAdministrador(
    val cargando: Boolean = true,
    val administradorId: String = "",
    val pendientes: Int = 0,
    val solicitudesPin: Int = 0,
    val activas: Int = 0,
    val inactivas: Int = 0,
    val error: Boolean = false,
    val irASinConexion: Boolean = false,
    val sinSesion: Boolean = false
)

/** P18 Inicio del Administrador: resumen de las cuentas y accesos a sus herramientas. */
class InicioAdministradorViewModel(
    private val cuentas: CuentasRepository,
    private val sesionRepository: SesionRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoInicioAdministrador())
    val estado: StateFlow<EstadoInicioAdministrador> = _estado.asStateFlow()

    private var yaSeMostro = false

    init {
        cargar()
    }

    private fun cargar() {
        val usuario = sesionRepository.usuarioActivo.value
        if (usuario == null || !Permisos.puedeAdministrarCuentas(usuario)) {
            _estado.update { it.copy(cargando = false, sinSesion = true) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(administradorId = usuario.id, error = false) }
            try {
                // Una sola consulta con todas las cuentas; los contadores se calculan aquí.
                val todas = cuentas.listarCuentas(FiltroCuentas.TODAS)
                _estado.update {
                    it.copy(
                        cargando = false,
                        pendientes = todas.count { c -> c.estado == EstadoCuenta.PENDIENTE },
                        solicitudesPin = todas.count { c -> c.solicitaRestablecimiento },
                        activas = todas.count { c -> c.estado == EstadoCuenta.ACTIVO },
                        inactivas = todas.count { c -> c.estado == EstadoCuenta.INACTIVO }
                    )
                }
            } catch (e: SinConexionException) {
                _estado.update { it.copy(cargando = false, irASinConexion = true) }
            } catch (e: ReglaNegocioException) {
                _estado.update { it.copy(cargando = false, error = true) }
            }
        }
    }

    fun navegacionSinConexionRealizada() {
        _estado.update { it.copy(irASinConexion = false) }
    }

    /** Al volver (por ejemplo, tras aprobar una cuenta) se recalculan los contadores. */
    fun alMostrarse() {
        if (yaSeMostro) cargar() else yaSeMostro = true
    }
}
