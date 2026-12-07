package com.byto.inventario.data.repository

import com.byto.inventario.data.local.LocalInventarioRepository
import com.byto.inventario.data.model.Alerta
import com.byto.inventario.data.model.EstadoAlerta
import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.ExistenciaDetalle
import com.byto.inventario.data.model.FiltroMovimientos
import com.byto.inventario.data.model.Movimiento
import com.byto.inventario.data.model.NuevoMovimiento
import com.byto.inventario.data.model.Producto
import com.byto.inventario.data.model.ResultadoMovimiento
import com.byto.inventario.data.model.Tablero
import com.byto.inventario.data.model.TipoAlerta
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.data.model.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositorio que usa la app en el EFT: une el almacenamiento externo y el local
 * (docs/decisiones_ET.md, "Almacenamiento local y externo").
 *
 * - **Backend ([remoto])**: fuente de verdad compartida. Toda lectura se pide primero ahí.
 * - **Room ([copia])**: guarda lo último que llegó del backend. Si el backend no responde,
 *   las lecturas se sirven desde la copia y [usandoCopiaLocal] avisa a la interfaz.
 * - Las escrituras (movimientos, reposiciones, cambios) exigen conexión: sin backend no se
 *   pueden validar las reglas ni repartir el cambio a los demás teléfonos.
 *
 * Es otro ejemplo de por qué los ViewModels dependen de la interfaz InventarioRepository:
 * reciben este objeto sin saber que adentro hay dos orígenes de datos.
 *
 * Implementa también [SimuladorConexion]: el interruptor oculto de la demo fuerza el modo
 * "sin conexión" sin tener que apagar el backend.
 *
 * @param alSesionInvalida se llama si el backend dice que la sesión ya no sirve (token
 * vencido): AppContainer la usa para cerrar la sesión y que la app vuelva al login.
 */
class InventarioConCopiaLocal(
    private val remoto: InventarioRepository,
    private val copia: LocalInventarioRepository,
    private val alSesionInvalida: () -> Unit = {}
) : InventarioRepository, SimuladorConexion, OrigenDatos {

    @Volatile
    override var sinConexion: Boolean = false

    private val _usandoCopiaLocal = MutableStateFlow(false)
    override val usandoCopiaLocal: StateFlow<Boolean> = _usandoCopiaLocal.asStateFlow()

    /**
     * Revisa cada error que pasa hacia los ViewModels. Polimorfismo: no pregunta de qué clase
     * es el error, sino qué acción sugiere. Si es VOLVER_AL_LOGIN, borra la copia local y avisa
     * para cerrar la sesión. El error sigue su camino: la pantalla igual se entera.
     */
    private suspend fun <T> vigilar(bloque: suspend () -> T): T = try {
        bloque()
    } catch (e: ErrorByto) {
        if (e.accion == AccionSugerida.VOLVER_AL_LOGIN) {
            try {
                copia.vaciar()
            } finally {
                _usandoCopiaLocal.value = false
                alSesionInvalida()
            }
        }
        throw e
    }

    /**
     * Lectura: backend primero y, si responde, se guarda una copia. Si no hay conexión, se usa
     * la copia; si la copia tampoco tiene ese dato, se informa "sin conexión" (P16).
     *
     * @param guardar guarda la respuesta en Room. Si falla, no se interrumpe la pantalla: la
     * copia es una ayuda, no la fuente de verdad.
     * @param vacioEsFaltante true si una lista vacía en la copia significa "no hay datos guardados".
     */
    private suspend fun <T> leer(
        desdeBackend: suspend () -> T,
        guardar: suspend (T) -> Unit = {},
        desdeCopia: suspend () -> T,
        vacioEsFaltante: Boolean = false
    ): T = vigilar {
        leerSinVigilar(desdeBackend, guardar, desdeCopia, vacioEsFaltante)
    }

    private suspend fun <T> leerSinVigilar(
        desdeBackend: suspend () -> T,
        guardar: suspend (T) -> Unit,
        desdeCopia: suspend () -> T,
        vacioEsFaltante: Boolean
    ): T {
        if (!sinConexion) {
            try {
                val respuesta = desdeBackend()
                _usandoCopiaLocal.value = false
                try {
                    guardar(respuesta)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // La copia no se pudo actualizar: se sigue con los datos del backend.
                }
                return respuesta
            } catch (e: SinConexionException) {
                // Se intenta con la copia local (abajo).
            }
        }
        val guardado = try {
            desdeCopia()
        } catch (e: ReglaNegocioException) {
            throw SinConexionException() // La copia no tiene ese dato.
        }
        if (vacioEsFaltante && guardado is List<*> && guardado.isEmpty()) throw SinConexionException()
        _usandoCopiaLocal.value = true
        return guardado
    }

    /** Escritura: solo con conexión. */
    private suspend fun <T> escribir(bloque: suspend () -> T): T = vigilar {
        if (sinConexion) throw SinConexionException()
        bloque().also { _usandoCopiaLocal.value = false }
    }

    // ---------- Sesión ----------

    /** La copia local es de quien inicia sesión: se borra lo que haya dejado otra persona. */
    override suspend fun autenticar(usuarioId: String, pin: String): Usuario = escribir {
        remoto.autenticar(usuarioId, pin).also { copia.vaciar() }
    }

    override suspend fun cerrarSesion() {
        if (!sinConexion) remoto.cerrarSesion()
        copia.vaciar()
        _usandoCopiaLocal.value = false
    }

    override suspend fun obtenerOperadores(): List<String> = escribir { remoto.obtenerOperadores() }

    // ---------- Lecturas (con copia local) ----------

    override suspend fun obtenerUbicaciones(usuarioId: String): List<Ubicacion> = leer(
        desdeBackend = { remoto.obtenerUbicaciones(usuarioId) },
        guardar = { copia.guardarUbicaciones(it) },
        desdeCopia = { copia.ubicacionesGuardadas() },
        vacioEsFaltante = true
    )

    override suspend fun obtenerExistencias(
        ubicacionId: String,
        busqueda: String?,
        estado: EstadoStock?
    ): List<ExistenciaDetalle> = leer(
        desdeBackend = { remoto.obtenerExistencias(ubicacionId, busqueda, estado) },
        guardar = { copia.guardarExistencias(it) },
        desdeCopia = { copia.obtenerExistencias(ubicacionId, busqueda, estado) },
        vacioEsFaltante = busqueda.isNullOrBlank() && estado == null
    )

    override suspend fun obtenerExistencia(ubicacionId: String, codigoInterno: String): ExistenciaDetalle = leer(
        desdeBackend = { remoto.obtenerExistencia(ubicacionId, codigoInterno) },
        guardar = { copia.guardarExistencias(listOf(it)) },
        desdeCopia = { copia.obtenerExistencia(ubicacionId, codigoInterno) }
    )

    override suspend fun buscarProductoPorEan(ean: String): Producto? = leer(
        desdeBackend = { remoto.buscarProductoPorEan(ean) },
        desdeCopia = { copia.buscarProductoPorEan(ean) }
    )

    override suspend fun obtenerMovimientos(filtro: FiltroMovimientos): List<Movimiento> = leer(
        desdeBackend = { remoto.obtenerMovimientos(filtro) },
        guardar = { copia.guardarMovimientos(it) },
        desdeCopia = { copia.obtenerMovimientos(filtro) }
    )

    override suspend fun obtenerAlertas(
        ubicacionId: String?,
        tipo: TipoAlerta?,
        estado: EstadoAlerta?
    ): List<Alerta> = leer(
        desdeBackend = { remoto.obtenerAlertas(ubicacionId, tipo, estado) },
        guardar = { copia.guardarAlertas(it) },
        desdeCopia = { copia.obtenerAlertas(ubicacionId, tipo, estado) }
    )

    /** El tablero guardado se calcula con las existencias y alertas que haya en la copia. */
    override suspend fun obtenerTablero(): Tablero = leer(
        desdeBackend = { remoto.obtenerTablero() },
        desdeCopia = { copia.obtenerTablero() }
    )

    // ---------- Escrituras (solo con conexión) ----------

    override suspend fun cambiarEstadoUbicacion(ubicacionId: String, activa: Boolean): Ubicacion =
        escribir { remoto.cambiarEstadoUbicacion(ubicacionId, activa) }

    override suspend fun registrarMovimiento(nuevo: NuevoMovimiento): ResultadoMovimiento =
        escribir { remoto.registrarMovimiento(nuevo) }

    override suspend fun declararReposicion(
        ubicacionId: String,
        codigoInterno: String,
        declaradaPor: String,
        observacion: String?
    ): Alerta = escribir { remoto.declararReposicion(ubicacionId, codigoInterno, declaradaPor, observacion) }

    override suspend fun marcarDescalceRevisado(alertaId: String): Alerta =
        escribir { remoto.marcarDescalceRevisado(alertaId) }
}
