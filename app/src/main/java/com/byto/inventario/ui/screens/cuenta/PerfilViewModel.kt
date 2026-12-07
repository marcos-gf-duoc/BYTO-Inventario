package com.byto.inventario.ui.screens.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.model.Usuario
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErrorCampo
import com.byto.inventario.domain.ValidacionFormulariosCuenta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Avisos de un solo uso de P23. */
enum class MensajePerfil { GUARDADO, ERROR }

data class EstadoPerfil(
    val usuario: Usuario? = null,
    val etiqueta: String = "",
    val error: ErrorCampo? = null,
    val guardando: Boolean = false,
    val mensaje: MensajePerfil? = null,
    val irASinConexion: Boolean = false,
    val sinSesion: Boolean = false
) {
    /** Guardar solo tiene sentido si la descripción cambió. */
    val hayCambios: Boolean get() = usuario != null && etiqueta.trim() != usuario.etiqueta
}

/** P23 Mi perfil: datos de la propia cuenta y cambio de la descripción visible. */
class PerfilViewModel(
    private val cuentas: CuentasRepository,
    private val sesionRepository: SesionRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoPerfil())
    val estado: StateFlow<EstadoPerfil> = _estado.asStateFlow()

    init {
        val usuario = sesionRepository.usuarioActivo.value
        _estado.update {
            if (usuario == null) it.copy(sinSesion = true) else it.copy(usuario = usuario, etiqueta = usuario.etiqueta)
        }
    }

    /** La regla se revisa con cada letra: el error aparece y desaparece mientras se escribe. */
    fun cambiarEtiqueta(texto: String) = _estado.update {
        val recortado = texto.take(ValidacionFormulariosCuenta.ETIQUETA_MAX + 10)
        it.copy(etiqueta = recortado, error = ValidacionFormulariosCuenta.validarEtiqueta(recortado))
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.guardando || !actual.hayCambios) return
        val error = ValidacionFormulariosCuenta.validarEtiqueta(actual.etiqueta)
        if (error != null) {
            _estado.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            try {
                val actualizado = cuentas.editarEtiqueta(actual.etiqueta)
                // Se conserva la ubicación elegida: solo cambia la descripción del usuario.
                sesionRepository.actualizarUsuario(actualizado)
                _estado.update {
                    it.copy(guardando = false, usuario = actualizado, etiqueta = actualizado.etiqueta, mensaje = MensajePerfil.GUARDADO)
                }
            } catch (e: SinConexionException) {
                _estado.update { it.copy(guardando = false, irASinConexion = true) }
            } catch (e: ReglaNegocioException) {
                _estado.update { it.copy(guardando = false, mensaje = MensajePerfil.ERROR) }
            }
        }
    }

    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }
    fun navegacionSinConexionRealizada() = _estado.update { it.copy(irASinConexion = false) }
}
