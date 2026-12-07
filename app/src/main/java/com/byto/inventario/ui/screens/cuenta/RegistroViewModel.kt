package com.byto.inventario.ui.screens.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.repository.CuentaRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErroresCuenta
import com.byto.inventario.domain.ValidacionCuenta
import com.byto.inventario.domain.ValidacionLogin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado de P18 Crear cuenta.
 *
 * @param errores errores visibles, uno por campo. Los de "obligatorio" aparecen recién
 * después del primer intento, para no marcar en rojo un formulario sin tocar.
 * @param creando se está enviando al servidor: el botón muestra carga y no se puede repetir.
 * @param errorGeneral falló por algo que no corresponde a un campo (por ejemplo, un 500).
 * @param nombreCreado nombre de la cuenta ya creada; null mientras no se haya creado.
 * @param irASinConexion true = la pantalla debe navegar a P16 (evento).
 */
data class EstadoRegistro(
    val nombre: String = "",
    val correo: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val errores: ErroresCuenta = ErroresCuenta(),
    val creando: Boolean = false,
    val errorGeneral: Boolean = false,
    val nombreCreado: String? = null,
    val irASinConexion: Boolean = false
) {
    /** El botón se habilita mientras no haya errores visibles ni un envío en curso. */
    val puedeCrear: Boolean get() = !creando && !errores.hayErrores

    /** true cuando el servidor ya creó la cuenta: la pantalla muestra la confirmación. */
    val cuentaCreada: Boolean get() = nombreCreado != null
}

/**
 * Valida el formulario con [ValidacionCuenta] (dominio) y le pide al backend crear la cuenta
 * a través de [CuentaRepository].
 *
 * El servidor siempre crea la cuenta con perfil Operador: nadie puede darse privilegios al
 * registrarse. Cambiar un rol es tarea del Administrador.
 */
class RegistroViewModel(private val cuentas: CuentaRepository) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoRegistro())
    val estado: StateFlow<EstadoRegistro> = _estado.asStateFlow()

    /** true después del primer toque en "Crear cuenta". */
    private var intentoCrear = false

    fun cambiarNombre(texto: String) = actualizar { it.copy(nombre = texto) }

    fun cambiarCorreo(texto: String) = actualizar { it.copy(correo = texto) }

    fun cambiarPassword(texto: String) = actualizar { it.copy(password = texto) }

    fun cambiarConfirmacion(texto: String) = actualizar { it.copy(confirmacion = texto) }

    /**
     * Aplica un cambio de la persona y recalcula los errores con la regla del dominio.
     * El error que vino del servidor (correo duplicado) se borra: correspondía a lo anterior.
     */
    private fun actualizar(cambio: (EstadoRegistro) -> EstadoRegistro) {
        _estado.update { actual ->
            val nuevo = cambio(actual)
            nuevo.copy(
                errores = if (intentoCrear) {
                    ValidacionCuenta.validarRegistro(
                        nuevo.nombre, nuevo.correo, nuevo.password, nuevo.confirmacion
                    )
                } else {
                    ErroresCuenta()
                },
                errorGeneral = false
            )
        }
    }

    /** Valida el formulario y, si está completo, le pide al servidor crear la cuenta. */
    fun crearCuenta() {
        if (_estado.value.creando) return
        intentoCrear = true
        actualizar { it }
        val actual = _estado.value
        if (actual.errores.hayErrores) return

        viewModelScope.launch {
            _estado.update { it.copy(creando = true) }
            try {
                val cuenta = cuentas.registrar(
                    nombre = actual.nombre.trim(),
                    correo = ValidacionLogin.normalizarCorreo(actual.correo),
                    password = actual.password
                )
                intentoCrear = false
                // Las contraseñas se borran del estado apenas se usan: no quedan en memoria.
                _estado.update {
                    it.copy(
                        creando = false,
                        password = "",
                        confirmacion = "",
                        nombreCreado = cuenta.nombre
                    )
                }
            } catch (e: SinConexionException) {
                _estado.update { it.copy(creando = false, irASinConexion = true) }
            } catch (e: ReglaNegocioException) {
                // El servidor rechazó los datos: el error va al campo que corresponde.
                val deCampo = ValidacionCuenta.desdeRechazo(e.codigo)
                _estado.update {
                    it.copy(
                        creando = false,
                        errores = deCampo ?: it.errores,
                        errorGeneral = deCampo == null
                    )
                }
            }
        }
    }

    /** La pantalla avisa que ya navegó a P16, para no volver a hacerlo. */
    fun navegacionSinConexionRealizada() {
        _estado.update { it.copy(irASinConexion = false) }
    }
}
