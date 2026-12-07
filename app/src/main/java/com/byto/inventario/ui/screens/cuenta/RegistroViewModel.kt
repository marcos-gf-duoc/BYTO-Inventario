package com.byto.inventario.ui.screens.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErrorCampo
import com.byto.inventario.domain.ErroresRegistro
import com.byto.inventario.domain.ValidacionFormulariosCuenta
import com.byto.inventario.domain.ValidacionLogin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado de P21 Crear cuenta.
 * @param idAsignado ID que entregó el backend (por ejemplo "OP-004"): la pantalla lo muestra en un diálogo.
 */
data class EstadoRegistro(
    val perfil: Perfil? = null,
    val etiqueta: String = "",
    val pin: String = "",
    val confirmacion: String = "",
    val errores: ErroresRegistro = ErroresRegistro(),
    val enviando: Boolean = false,
    val errorGeneral: Boolean = false,
    val idAsignado: String? = null,
    val irASinConexion: Boolean = false
) {
    val puedeEnviar: Boolean get() = !enviando && !errores.hayErrores
}

/** P21: solicita una cuenta nueva, que queda pendiente de aprobación. */
class RegistroViewModel(private val cuentas: CuentasRepository) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoRegistro())
    val estado: StateFlow<EstadoRegistro> = _estado.asStateFlow()

    /** Los errores de "obligatorio" aparecen después del primer intento, no en un formulario recién abierto. */
    private var intentoEnviar = false

    fun elegirPerfil(perfil: Perfil) = cambiar { it.copy(perfil = perfil) }
    fun cambiarEtiqueta(texto: String) = cambiar { it.copy(etiqueta = texto.take(ValidacionFormulariosCuenta.ETIQUETA_MAX + 10)) }
    fun cambiarPin(texto: String) = cambiar { it.copy(pin = ValidacionLogin.limpiarPin(texto)) }
    fun cambiarConfirmacion(texto: String) = cambiar { it.copy(confirmacion = ValidacionLogin.limpiarPin(texto)) }

    private fun cambiar(cambio: (EstadoRegistro) -> EstadoRegistro) {
        _estado.update { actual ->
            val nuevo = cambio(actual)
            nuevo.copy(errores = erroresVisibles(nuevo), errorGeneral = false)
        }
    }

    /**
     * Antes del primer intento solo se muestran los errores que ayudan mientras se escribe
     * (PIN débil, confirmación distinta); los de "falta completar" esperan al botón.
     */
    private fun erroresVisibles(e: EstadoRegistro): ErroresRegistro {
        val todos = ValidacionFormulariosCuenta.validarRegistro(e.perfil, e.etiqueta, e.pin, e.confirmacion)
        if (intentoEnviar) return todos
        return ErroresRegistro(
            pin = todos.pin.takeIf { it == ErrorCampo.PIN_DEBIL },
            confirmacion = todos.confirmacion.takeIf { it == ErrorCampo.PIN_NO_COINCIDE && e.confirmacion.length == e.pin.length }
        )
    }

    fun enviar() {
        if (_estado.value.enviando) return
        intentoEnviar = true
        cambiar { it }
        val actual = _estado.value
        val perfil = actual.perfil
        if (actual.errores.hayErrores || perfil == null) return

        viewModelScope.launch {
            _estado.update { it.copy(enviando = true) }
            try {
                val cuenta = cuentas.registrar(perfil, actual.etiqueta, actual.pin, actual.confirmacion)
                // Los PIN se borran del estado apenas se envían: no quedan en memoria.
                _estado.update { it.copy(enviando = false, pin = "", confirmacion = "", idAsignado = cuenta.id) }
            } catch (e: SinConexionException) {
                _estado.update { it.copy(enviando = false, irASinConexion = true) }
            } catch (e: ReglaNegocioException) {
                // Si el backend rechaza un campo (por ejemplo PIN_DEBIL), el error va a ese campo.
                val deCampo = ValidacionFormulariosCuenta.desdeRechazo(e.codigo)
                _estado.update {
                    it.copy(
                        enviando = false,
                        errores = when (deCampo?.first) {
                            "pin" -> it.errores.copy(pin = deCampo.second)
                            "confirmacion" -> it.errores.copy(confirmacion = deCampo.second)
                            "perfil" -> it.errores.copy(perfil = deCampo.second)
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
