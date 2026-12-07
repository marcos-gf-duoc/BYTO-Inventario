package com.byto.inventario.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.repository.CuentaRepository
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SimuladorConexion
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.AsociacionUsuarios
import com.byto.inventario.domain.ErroresLogin
import com.byto.inventario.domain.ValidacionLogin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado de P01 Login.
 * @param errores errores que se muestran ahora, uno por campo. Los de "obligatorio" solo
 * aparecen después del primer intento, para no marcar en rojo un formulario recién abierto.
 * @param ingresando se está verificando: el botón muestra carga y no se puede tocar otra vez.
 * @param errorGeneral el ingreso falló por algo que no es de un campo.
 * @param sesionIniciada credenciales correctas: la pantalla debe navegar a P02 (evento).
 * @param irASinConexion true = la pantalla debe navegar a P16 (evento).
 * @param conexionSimuladaCortada true = el interruptor oculto de la demo está activo.
 */
data class EstadoLogin(
    val correo: String = "",
    val password: String = "",
    val errores: ErroresLogin = ErroresLogin(),
    val ingresando: Boolean = false,
    val errorGeneral: Boolean = false,
    val sesionIniciada: Boolean = false,
    val irASinConexion: Boolean = false,
    val conexionSimuladaCortada: Boolean = false
) {
    /** El botón se habilita mientras no haya errores visibles ni una verificación en curso. */
    val puedeIngresar: Boolean get() = !ingresando && !errores.hayErrores
}

/**
 * Valida el formato con [ValidacionLogin] (dominio) y le pide al servidor, a través de
 * [CuentaRepository], que verifique el correo y la contraseña.
 *
 * @param cuentas cuentas del backend: deciden QUIÉN entra.
 * @param inventario datos locales: entregan el usuario de demostración con las ubicaciones
 * que corresponden al perfil de la cuenta (ver [AsociacionUsuarios]).
 * @param simulador solo para la demo: permite cortar la conexión simulada con el
 * interruptor oculto.
 */
class LoginViewModel(
    private val cuentas: CuentaRepository,
    private val inventario: InventarioRepository,
    private val sesionRepository: SesionRepository,
    private val simulador: SimuladorConexion
) : ViewModel() {

    private val _estado = MutableStateFlow(
        EstadoLogin(conexionSimuladaCortada = simulador.sinConexion)
    )
    val estado: StateFlow<EstadoLogin> = _estado.asStateFlow()

    /** true después del primer toque en "Ingresar". */
    private var intentoIngresar = false

    fun cambiarCorreo(texto: String) {
        actualizar { it.copy(correo = texto) }
    }

    fun cambiarPassword(texto: String) {
        actualizar { it.copy(password = texto) }
    }

    /**
     * Aplica un cambio de la persona y recalcula los errores con la regla del dominio.
     * El error que dio el servidor (credenciales incorrectas) se borra: correspondía a lo
     * que estaba escrito antes.
     */
    private fun actualizar(cambio: (EstadoLogin) -> EstadoLogin) {
        _estado.update { actual ->
            val nuevo = cambio(actual)
            nuevo.copy(
                errores = if (intentoIngresar) {
                    ValidacionLogin.validar(nuevo.correo, nuevo.password)
                } else {
                    ErroresLogin()
                },
                errorGeneral = false
            )
        }
    }

    /** Valida el formulario y, si está completo, pide al servidor verificar las credenciales. */
    fun ingresar() {
        if (_estado.value.ingresando) return
        intentoIngresar = true
        actualizar { it }
        val actual = _estado.value
        if (actual.errores.hayErrores) return

        viewModelScope.launch {
            _estado.update { it.copy(ingresando = true) }
            try {
                // Con el interruptor de la demo activo se va a P16 sin llamar al servidor.
                if (simulador.sinConexion) throw SinConexionException()
                // 1. El servidor autentica la cuenta.
                val cuenta = cuentas.iniciarSesion(
                    ValidacionLogin.normalizarCorreo(actual.correo), actual.password
                )
                // 2. La asignación de tiendas sigue simulada en el teléfono: se toma la del
                //    usuario de demostración del mismo perfil, con el nombre y el perfil de la cuenta.
                val idDemo = AsociacionUsuarios.usuarioDemoPara(cuenta.perfil)
                val usuarioDemo = inventario.obtenerUsuariosDemo().first { it.id == idDemo }
                sesionRepository.iniciarSesion(
                    usuarioDemo.copy(perfil = cuenta.perfil, etiqueta = cuenta.nombre),
                    cuenta
                )
                intentoIngresar = false
                // La contraseña se borra del estado apenas se usa: no queda escrita si se vuelve al login.
                _estado.update { it.copy(ingresando = false, password = "", sesionIniciada = true) }
            } catch (e: SinConexionException) {
                _estado.update { it.copy(ingresando = false, irASinConexion = true) }
            } catch (e: ReglaNegocioException) {
                // El servidor rechazó las credenciales: el error va al campo que corresponde.
                val deCampo = ValidacionLogin.desdeRechazo(e.codigo)
                _estado.update {
                    it.copy(
                        ingresando = false,
                        errores = deCampo ?: it.errores,
                        errorGeneral = deCampo == null
                    )
                }
            }
        }
    }

    /** La pantalla avisa que ya navegó a P02, para no volver a hacerlo. */
    fun navegacionInicioRealizada() {
        _estado.update { it.copy(sesionIniciada = false) }
    }

    /** La pantalla avisa que ya navegó a P16, para no volver a hacerlo. */
    fun navegacionSinConexionRealizada() {
        _estado.update { it.copy(irASinConexion = false) }
    }

    /** Interruptor oculto de la demo (mantener presionado el título). */
    fun alternarConexionSimulada() {
        simulador.sinConexion = !simulador.sinConexion
        _estado.update { it.copy(conexionSimuladaCortada = simulador.sinConexion) }
    }
}
