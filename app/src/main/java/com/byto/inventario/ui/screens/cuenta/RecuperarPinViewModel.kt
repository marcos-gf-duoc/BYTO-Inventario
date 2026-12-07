package com.byto.inventario.ui.screens.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErrorCampo
import com.byto.inventario.domain.ValidacionFormulariosCuenta
import com.byto.inventario.domain.ValidacionLogin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de P22. [enviada] = se muestra el aviso de solicitud enviada. */
data class EstadoRecuperarPin(
    val usuarioId: String = "",
    val error: ErrorCampo? = null,
    val enviando: Boolean = false,
    val enviada: Boolean = false,
    val errorGeneral: Boolean = false,
    val irASinConexion: Boolean = false
)

/**
 * P22 Recuperar PIN: pide al Administrador un PIN temporal. El aviso final es el mismo exista
 * o no el ID, igual que en el backend: así nadie averigua qué cuentas existen.
 */
class RecuperarPinViewModel(private val cuentas: CuentasRepository) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoRecuperarPin())
    val estado: StateFlow<EstadoRecuperarPin> = _estado.asStateFlow()

    fun cambiarUsuarioId(texto: String) =
        _estado.update { it.copy(usuarioId = texto, error = null, enviada = false, errorGeneral = false) }

    fun enviar() {
        val actual = _estado.value
        if (actual.enviando) return
        val error = ValidacionFormulariosCuenta.validarRecuperacion(actual.usuarioId)
        if (error != null) {
            _estado.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true) }
            try {
                cuentas.solicitarRecuperacion(ValidacionLogin.normalizarId(actual.usuarioId))
                _estado.update { it.copy(enviando = false, enviada = true) }
            } catch (e: SinConexionException) {
                _estado.update { it.copy(enviando = false, irASinConexion = true) }
            } catch (e: ReglaNegocioException) {
                _estado.update { it.copy(enviando = false, errorGeneral = true) }
            }
        }
    }

    fun navegacionSinConexionRealizada() = _estado.update { it.copy(irASinConexion = false) }
}
