package com.byto.inventario.ui.screens.administrador

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.Permisos
import com.byto.inventario.ui.navigation.Pantalla
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de P19. */
data class EstadoGestionUsuarios(
    val cargando: Boolean = true,
    val filtro: FiltroCuentas = FiltroCuentas.PENDIENTES,
    val cuentas: List<Cuenta> = emptyList(),
    val error: Boolean = false,
    val irASinConexion: Boolean = false,
    val sinSesion: Boolean = false
)

/** P19 Gestión de usuarios: lista de cuentas filtrada (solo Administrador). */
class GestionUsuariosViewModel(
    private val cuentas: CuentasRepository,
    private val sesionRepository: SesionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    /** El filtro puede llegar desde P18 (por ejemplo, al tocar "Solicitudes de PIN"). */
    private val filtroInicial = savedStateHandle.get<String>(Pantalla.ARG_FILTRO)
        ?.let { texto -> FiltroCuentas.entries.find { it.name == texto } }
        ?: FiltroCuentas.PENDIENTES

    private val _estado = MutableStateFlow(EstadoGestionUsuarios(filtro = filtroInicial))
    val estado: StateFlow<EstadoGestionUsuarios> = _estado.asStateFlow()

    private var carga: Job? = null
    private var yaSeMostro = false

    init {
        cargar()
    }

    fun cambiarFiltro(filtro: FiltroCuentas) {
        if (filtro == _estado.value.filtro) return
        _estado.update { it.copy(filtro = filtro) }
        cargar()
    }

    private fun cargar() {
        val usuario = sesionRepository.usuarioActivo.value
        if (usuario == null || !Permisos.puedeAdministrarCuentas(usuario)) {
            _estado.update { it.copy(cargando = false, sinSesion = true) }
            return
        }
        // Si se cambia de filtro rápido, la carga anterior se cancela para que no pise a la nueva.
        carga?.cancel()
        carga = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = false) }
            try {
                val lista = cuentas.listarCuentas(_estado.value.filtro)
                _estado.update { it.copy(cargando = false, cuentas = lista) }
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

    /** Al volver de editar una cuenta, la lista se recarga (pudo cambiar de estado). */
    fun alMostrarse() {
        if (yaSeMostro) cargar() else yaSeMostro = true
    }
}
