package com.byto.inventario.ui.screens.administrador

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoUbicacion
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.data.repository.SinConexionException
import com.byto.inventario.domain.ErrorCuenta
import com.byto.inventario.domain.Permisos
import com.byto.inventario.domain.ValidacionCuenta
import com.byto.inventario.ui.navigation.Pantalla
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Acciones que piden confirmar antes de hacerse (no se pueden deshacer fácilmente). */
enum class ConfirmacionCuenta { RECHAZAR, DESACTIVAR, PIN_TEMPORAL }

/** Avisos de un solo uso, que la pantalla muestra en una barra inferior. */
enum class MensajeCuenta { APROBADA, GUARDADA, DESACTIVADA, REACTIVADA, ERROR_SERVIDOR }

/**
 * Estado de P20.
 * @param tiendas tiendas que se pueden asignar (Operador y consulta del Encargado).
 * @param bodegas bodegas que se pueden asignar (Encargado).
 * @param errorUbicaciones error del campo; solo se muestra después del primer intento de guardar.
 * @param pinTemporal PIN recién generado: se muestra una sola vez en un diálogo.
 * @param cerrar la cuenta ya no existe (solicitud rechazada): la pantalla vuelve a la lista.
 */
data class EstadoEditarCuenta(
    val cargando: Boolean = true,
    val cuenta: Cuenta? = null,
    val tiendas: List<Ubicacion> = emptyList(),
    val bodegas: List<Ubicacion> = emptyList(),
    val tiendasElegidas: Set<String> = emptySet(),
    val bodegaElegida: String? = null,
    val consultaElegidas: Set<String> = emptySet(),
    val errorUbicaciones: ErrorCuenta? = null,
    val enviando: Boolean = false,
    val confirmar: ConfirmacionCuenta? = null,
    val pinTemporal: String? = null,
    val mensaje: MensajeCuenta? = null,
    val cerrar: Boolean = false,
    val error: Boolean = false,
    val irASinConexion: Boolean = false,
    val sinSesion: Boolean = false
) {
    /** Tiendas que abastece la bodega elegida: las que puede consultar el Encargado. */
    val tiendasDeLaBodega: List<Ubicacion>
        get() = tiendas.filter { it.dependeDeId == bodegaElegida }

    /** Operador y Encargado llevan ubicaciones; el Gerente ve todas. */
    val llevaUbicaciones: Boolean
        get() = cuenta?.perfil == Perfil.OPERADOR || cuenta?.perfil == Perfil.ENCARGADO_BODEGA
}

/**
 * P20 Editar cuenta (solo Administrador): aprobar o rechazar una solicitud, asignar
 * ubicaciones, desactivar o reactivar, y generar un PIN temporal.
 *
 * Valida con [ValidacionCuenta] (dominio) antes de enviar; el backend vuelve a validar.
 */
class EditarCuentaViewModel(
    private val cuentas: CuentasRepository,
    private val inventario: InventarioRepository,
    private val sesionRepository: SesionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val usuarioId: String = savedStateHandle.get<String>(Pantalla.ARG_USUARIO_ID).orEmpty()

    private val _estado = MutableStateFlow(EstadoEditarCuenta())
    val estado: StateFlow<EstadoEditarCuenta> = _estado.asStateFlow()

    /** true después del primer intento de guardar: desde ahí el error del campo se ve al instante. */
    private var intentoGuardar = false

    init {
        cargar()
    }

    private fun cargar() {
        val admin = sesionRepository.usuarioActivo.value
        if (admin == null || !Permisos.puedeAdministrarCuentas(admin)) {
            _estado.update { it.copy(cargando = false, sinSesion = true) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = false) }
            try {
                // La cuenta (microservicio de usuarios) y las ubicaciones (inventario) se piden a la vez.
                val (cuenta, ubicaciones) = coroutineScope {
                    val pedidoCuenta = async { cuentas.obtenerCuenta(usuarioId) }
                    val pedidoUbicaciones = async { inventario.obtenerUbicaciones(admin.id) }
                    pedidoCuenta.await() to pedidoUbicaciones.await()
                }
                mostrar(cuenta, ubicaciones)
            } catch (e: SinConexionException) {
                _estado.update { it.copy(cargando = false, irASinConexion = true) }
            } catch (e: ReglaNegocioException) {
                _estado.update { it.copy(cargando = false, error = true) }
            }
        }
    }

    /** Copia en el formulario las ubicaciones que la cuenta ya tiene. */
    private fun mostrar(cuenta: Cuenta, ubicaciones: List<Ubicacion>) {
        val bodegaActual = if (cuenta.perfil == Perfil.ENCARGADO_BODEGA) cuenta.ubicacionesIds.firstOrNull() else null
        _estado.update {
            it.copy(
                cargando = false,
                cuenta = cuenta,
                tiendas = ubicaciones.filter { u -> u.tipo == TipoUbicacion.TIENDA },
                bodegas = ubicaciones.filter { u -> u.tipo == TipoUbicacion.BODEGA },
                tiendasElegidas = if (cuenta.perfil == Perfil.OPERADOR) cuenta.ubicacionesIds.toSet() else emptySet(),
                bodegaElegida = bodegaActual,
                consultaElegidas = cuenta.ubicacionesConsultaIds.toSet()
            )
        }
    }

    // ---------- Campos del formulario ----------

    fun alternarTienda(id: String) = cambiar { it.copy(tiendasElegidas = it.tiendasElegidas alternar id) }

    /** Al cambiar de bodega se proponen todas sus tiendas para consulta (es lo habitual). */
    fun elegirBodega(id: String) = cambiar { actual ->
        val nuevas = actual.tiendas.filter { it.dependeDeId == id }.map { it.id }.toSet()
        actual.copy(bodegaElegida = id, consultaElegidas = nuevas)
    }

    fun alternarConsulta(id: String) = cambiar { it.copy(consultaElegidas = it.consultaElegidas alternar id) }

    /** Aplica un cambio y, si ya se intentó guardar, recalcula el error del campo. */
    private fun cambiar(cambio: (EstadoEditarCuenta) -> EstadoEditarCuenta) {
        _estado.update { actual ->
            val nuevo = cambio(actual)
            nuevo.copy(errorUbicaciones = if (intentoGuardar) errorPara(nuevo, EstadoCuenta.ACTIVO) else null)
        }
    }

    private fun errorPara(e: EstadoEditarCuenta, destino: EstadoCuenta): ErrorCuenta? {
        val cuenta = e.cuenta ?: return null
        return ValidacionCuenta.validar(cuenta.perfil, destino, e.tiendasElegidas, e.bodegaElegida)
    }

    // ---------- Acciones ----------

    /** PENDIENTE → ACTIVO con las ubicaciones elegidas. */
    fun aprobar() = guardarComo(EstadoCuenta.ACTIVO, MensajeCuenta.APROBADA)

    /** Guarda las ubicaciones de una cuenta activa. */
    fun guardar() = guardarComo(EstadoCuenta.ACTIVO, MensajeCuenta.GUARDADA)

    /** INACTIVO → ACTIVO (también exige ubicaciones). */
    fun reactivar() = guardarComo(EstadoCuenta.ACTIVO, MensajeCuenta.REACTIVADA)

    fun pedirDesactivar() = _estado.update { it.copy(confirmar = ConfirmacionCuenta.DESACTIVAR) }
    fun pedirRechazar() = _estado.update { it.copy(confirmar = ConfirmacionCuenta.RECHAZAR) }
    fun pedirPinTemporal() = _estado.update { it.copy(confirmar = ConfirmacionCuenta.PIN_TEMPORAL) }
    fun cancelarConfirmacion() = _estado.update { it.copy(confirmar = null) }

    /** La persona confirmó en el diálogo: se hace la acción pendiente. */
    fun confirmar() {
        val accion = _estado.value.confirmar ?: return
        _estado.update { it.copy(confirmar = null) }
        when (accion) {
            ConfirmacionCuenta.DESACTIVAR -> guardarComo(EstadoCuenta.INACTIVO, MensajeCuenta.DESACTIVADA)
            ConfirmacionCuenta.RECHAZAR -> enviar { cuentas.rechazarSolicitud(usuarioId); _estado.update { it.copy(cerrar = true) } }
            ConfirmacionCuenta.PIN_TEMPORAL -> enviar {
                val pin = cuentas.generarPinTemporal(usuarioId)
                // La cuenta cambió (ya no pide PIN y tendrá que cambiarlo): se vuelve a leer.
                val cuenta = cuentas.obtenerCuenta(usuarioId)
                _estado.update { it.copy(pinTemporal = pin, cuenta = cuenta) }
            }
        }
    }

    private fun guardarComo(destino: EstadoCuenta, aviso: MensajeCuenta) {
        val actual = _estado.value
        val cuenta = actual.cuenta ?: return
        if (destino == EstadoCuenta.ACTIVO) {
            intentoGuardar = true
            val error = errorPara(actual, destino)
            _estado.update { it.copy(errorUbicaciones = error) }
            if (error != null) return
        }
        // Lo que se envía depende del perfil: el Operador trabaja en tiendas; el Encargado,
        // en su bodega y consulta tiendas; el Gerente no lleva ubicaciones.
        val (trabajo, consulta) = when (cuenta.perfil) {
            Perfil.OPERADOR -> actual.tiendasElegidas.sorted() to emptyList()
            Perfil.ENCARGADO_BODEGA -> listOfNotNull(actual.bodegaElegida) to
                actual.consultaElegidas.filter { id -> actual.tiendasDeLaBodega.any { it.id == id } }.sorted()
            else -> emptyList<String>() to emptyList()
        }
        enviar {
            val actualizada = cuentas.actualizarCuenta(usuarioId, destino, trabajo, consulta)
            _estado.update { it.copy(cuenta = actualizada, mensaje = aviso) }
        }
    }

    /** Envío común: evita el doble toque y traduce los errores a lo que muestra la pantalla. */
    private fun enviar(bloque: suspend () -> Unit) {
        if (_estado.value.enviando) return
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true) }
            try {
                bloque()
            } catch (e: SinConexionException) {
                _estado.update { it.copy(irASinConexion = true) }
            } catch (e: ReglaNegocioException) {
                _estado.update { it.copy(mensaje = MensajeCuenta.ERROR_SERVIDOR) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }

    // ---------- Eventos ya atendidos por la pantalla ----------

    fun pinMostrado() = _estado.update { it.copy(pinTemporal = null) }
    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }
    fun navegacionSinConexionRealizada() = _estado.update { it.copy(irASinConexion = false) }

    /** Agrega el elemento si no está, o lo quita si ya está (casillas de verificación). */
    private infix fun Set<String>.alternar(id: String): Set<String> = if (id in this) this - id else this + id
}
