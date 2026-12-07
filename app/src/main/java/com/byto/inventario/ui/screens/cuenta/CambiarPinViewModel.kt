package com.byto.inventario.ui.screens.cuenta

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErrorCampo
import com.byto.inventario.domain.ErroresCambioPin
import com.byto.inventario.domain.ValidacionFormulariosCuenta
import com.byto.inventario.domain.ValidacionLogin
import com.byto.inventario.ui.navigation.Pantalla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado de P24.
 * @param obligatorio se ingresó con un PIN temporal: no se puede seguir sin cambiarlo.
 * @param listo el PIN se cambió: la pantalla sigue al inicio (obligatorio) o vuelve atrás.
 */
data class EstadoCambiarPin(
    val obligatorio: Boolean = false,
    val actual: String = "",
    val nuevo: String = "",
    val confirmacion: String = "",
    val errores: ErroresCambioPin = ErroresCambioPin(),
    val enviando: Boolean = false,
    val errorGeneral: Boolean = false,
    val listo: Boolean = false,
    val irASinConexion: Boolean = false,
    val sinSesion: Boolean = false
) {
    val puedeGuardar: Boolean get() = !enviando && !errores.hayErrores
}

/** P24 Cambiar PIN: desde "Mi perfil" o, obligatoriamente, al ingresar con un PIN temporal. */
class CambiarPinViewModel(
    private val cuentas: CuentasRepository,
    private val sesionRepository: SesionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _estado = MutableStateFlow(
        EstadoCambiarPin(
            obligatorio = savedStateHandle.get<String>(Pantalla.ARG_OBLIGATORIO).toBoolean(),
            sinSesion = sesionRepository.usuarioActivo.value == null
        )
    )
    val estado: StateFlow<EstadoCambiarPin> = _estado.asStateFlow()

    private var intentoGuardar = false

    fun cambiarActual(texto: String) = cambiar { it.copy(actual = ValidacionLogin.limpiarPin(texto)) }
    fun cambiarNuevo(texto: String) = cambiar { it.copy(nuevo = ValidacionLogin.limpiarPin(texto)) }
    fun cambiarConfirmacion(texto: String) = cambiar { it.copy(confirmacion = ValidacionLogin.limpiarPin(texto)) }

    private fun cambiar(cambio: (EstadoCambiarPin) -> EstadoCambiarPin) = _estado.update { actual ->
        val nuevo = cambio(actual)
        val todos = ValidacionFormulariosCuenta.validarCambioPin(nuevo.actual, nuevo.nuevo, nuevo.confirmacion)
        nuevo.copy(
            // Antes del primer intento solo se avisa el PIN débil, que ayuda mientras se escribe.
            errores = if (intentoGuardar) todos else ErroresCambioPin(
                nuevo = todos.nuevo.takeIf { it == ErrorCampo.PIN_DEBIL }
            ),
            errorGeneral = false
        )
    }

    fun guardar() {
        if (_estado.value.enviando) return
        intentoGuardar = true
        cambiar { it }
        val e = _estado.value
        if (e.errores.hayErrores) return
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true) }
            try {
                val usuario = cuentas.cambiarPin(e.actual, e.nuevo, e.confirmacion)
                // El usuario ya no debe cambiar su PIN: se actualiza la sesión.
                sesionRepository.actualizarUsuario(usuario)
                _estado.update { it.copy(enviando = false, actual = "", nuevo = "", confirmacion = "", listo = true) }
            } catch (ex: SinConexionException) {
                _estado.update { it.copy(enviando = false, irASinConexion = true) }
            } catch (ex: ReglaNegocioException) {
                val deCampo = ValidacionFormulariosCuenta.desdeRechazo(ex.codigo)
                _estado.update {
                    it.copy(
                        enviando = false,
                        errores = when (deCampo?.first) {
                            "actual" -> it.errores.copy(actual = deCampo.second)
                            "pin" -> it.errores.copy(nuevo = deCampo.second)
                            "confirmacion" -> it.errores.copy(confirmacion = deCampo.second)
                            else -> it.errores
                        },
                        errorGeneral = deCampo == null
                    )
                }
            }
        }
    }

    fun navegacionSinConexionRealizada() = _estado.update { it.copy(irASinConexion = false) }
}
