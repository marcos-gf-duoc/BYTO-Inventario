package com.byto.inventario.data.remote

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
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SesionInvalidaException
import com.byto.inventario.data.repository.SinPermisoException
import com.byto.inventario.data.repository.SinConexionException
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParseException
import retrofit2.HttpException
import java.io.IOException
import java.time.format.DateTimeParseException

/**
 * Repositorio del EFT: habla con los microservicios por HTTP (Retrofit).
 * Cumple la misma interfaz que el repositorio local, así que los ViewModels no cambian.
 *
 * El backend es la autoridad: decide permisos, aplica las reglas y asigna IDs y horas.
 * Por eso aquí se ignoran los parámetros que el servidor saca de la sesión (usuarioId,
 * operadorId, declaradaPor): nadie puede actuar a nombre de otro.
 */
class RemoteInventarioRepository(
    private val apiUsuarios: ApiUsuarios,
    private val apiInventario: ApiInventario,
    private val token: TokenSesion
) : InventarioRepository {

    private val gson = Gson()

    /**
     * Toda llamada pasa por aquí y traduce los errores a las excepciones de la app:
     * - IOException (sin red, servidor apagado, tiempo agotado) → SinConexionException (P16).
     * - HttpException (respuesta 4xx/5xx) → ReglaNegocioException con el "codigo" del JSON de error.
     *   503 significa que un microservicio no alcanza a otro: también es "sin conexión".
     * - JSON con un formato inesperado → ReglaNegocioException("RESPUESTA_INVALIDA").
     */
    private suspend fun <T> llamar(bloque: suspend () -> T): T = try {
        bloque()
    } catch (e: HttpException) {
        throw traducir(e)
    } catch (e: IOException) {
        // Se registra la causa técnica para depurar (no incluye el token ni los datos enviados).
        Log.w(ETIQUETA_LOG, "Sin conexión con el backend: ${e.javaClass.simpleName}: ${e.message}")
        throw SinConexionException()
    } catch (e: JsonParseException) {
        throw ReglaNegocioException("RESPUESTA_INVALIDA", "Respuesta del servidor con formato inesperado.")
    } catch (e: DateTimeParseException) {
        throw ReglaNegocioException("RESPUESTA_INVALIDA", "Fecha del servidor con formato inesperado.")
    }

    /** Lee el JSON { "codigo", "mensaje" } del cuerpo de error. */
    internal fun traducir(e: HttpException): Exception {
        if (e.code() == 503) return SinConexionException()
        val cuerpo = try {
            e.response()?.errorBody()?.string()
        } catch (io: IOException) {
            null
        }
        val error = try {
            cuerpo?.let { gson.fromJson(it, ErrorDto::class.java) }
        } catch (j: JsonParseException) {
            null
        }
        val codigo = error?.codigo ?: "HTTP_${e.code()}"
        val mensaje = error?.mensaje ?: "El servidor respondió ${e.code()}."
        // Se elige la subclase según el código: así quien la atrapa sabe qué hacer (su "accion").
        // Ojo: PIN_INCORRECTO también es 401, pero es un error del formulario, no una sesión vencida.
        return when (codigo) {
            in CODIGOS_SESION_INVALIDA -> SesionInvalidaException(codigo, mensaje)
            "SIN_PERMISO" -> SinPermisoException(codigo, mensaje)
            else -> ReglaNegocioException(codigo, mensaje)
        }
    }

    // ---------- Sesión (microservicio de usuarios) ----------

    /** 13. Si las credenciales son correctas, guarda el token para las siguientes peticiones. */
    override suspend fun autenticar(usuarioId: String, pin: String): Usuario = llamar {
        val respuesta = apiUsuarios.iniciarSesion(SolicitudLoginDto(usuarioId, pin))
        val usuario = respuesta.usuario.aModelo()
        token.valor = respuesta.token
        usuario
    }

    /** Avisa al servidor y olvida el token, aunque el aviso falle (por ejemplo, sin red). */
    override suspend fun cerrarSesion() {
        try {
            if (token.valor != null) llamar { apiUsuarios.cerrarSesion() }
        } catch (e: SinConexionException) {
            // Sin red el token igual vence a las 12 horas; lo importante es olvidarlo aquí.
        } catch (e: ReglaNegocioException) {
            // Ya estaba cerrada o vencida: nada que hacer.
        } finally {
            token.valor = null
        }
    }

    override suspend fun obtenerOperadores(): List<String> = llamar { apiUsuarios.operadores() }

    // ---------- Inventario ----------

    /** 2. El servidor sabe quién pide (por el token); [usuarioId] no se envía. */
    override suspend fun obtenerUbicaciones(usuarioId: String): List<Ubicacion> =
        llamar { apiInventario.ubicaciones().map { it.aModelo() } }

    override suspend fun cambiarEstadoUbicacion(ubicacionId: String, activa: Boolean): Ubicacion =
        llamar { apiInventario.cambiarEstadoUbicacion(ubicacionId, CambioEstadoUbicacionDto(activa)).aModelo() }

    override suspend fun obtenerExistencias(
        ubicacionId: String,
        busqueda: String?,
        estado: EstadoStock?
    ): List<ExistenciaDetalle> = llamar {
        apiInventario.existencias(ubicacionId, busqueda?.trim()?.ifEmpty { null }, estado).map { it.aModelo() }
    }

    override suspend fun obtenerExistencia(ubicacionId: String, codigoInterno: String): ExistenciaDetalle =
        llamar { apiInventario.existencia(ubicacionId, codigoInterno).aModelo() }

    /** 6. Un 404 no es un error aquí: significa "no hay producto con ese código" (null). */
    override suspend fun buscarProductoPorEan(ean: String): Producto? = try {
        llamar { apiInventario.productoPorEan(ean.trim()).aModelo() }
    } catch (e: ReglaNegocioException) {
        if (e.codigo == "NO_ENCONTRADO") null else throw e
    }

    /** 7. El operador no se envía: el servidor lo toma de la sesión. */
    override suspend fun registrarMovimiento(nuevo: NuevoMovimiento): ResultadoMovimiento = llamar {
        apiInventario.registrarMovimiento(
            NuevoMovimientoDto(nuevo.tipo, nuevo.ubicacionId, nuevo.codigoInterno, nuevo.cantidad, nuevo.motivo, nuevo.observacion)
        ).aModelo()
    }

    /** 8. Las fechas viajan en ISO-8601 UTC ("2026-10-16T03:00:00Z"); Instant.toString ya da ese formato. */
    override suspend fun obtenerMovimientos(filtro: FiltroMovimientos): List<Movimiento> = llamar {
        apiInventario.movimientos(
            filtro.ubicacionId, filtro.usuarioId, filtro.tipo, filtro.desde?.toString(), filtro.hasta?.toString()
        ).map { it.aModelo() }
    }

    override suspend fun obtenerAlertas(
        ubicacionId: String?,
        tipo: TipoAlerta?,
        estado: EstadoAlerta?
    ): List<Alerta> = llamar { apiInventario.alertas(ubicacionId, tipo, estado).map { it.aModelo() } }

    /** 10. Quién la declara lo decide la sesión, no [declaradaPor]. */
    override suspend fun declararReposicion(
        ubicacionId: String,
        codigoInterno: String,
        declaradaPor: String,
        observacion: String?
    ): Alerta = llamar {
        apiInventario.declararReposicion(NuevaReposicionDto(ubicacionId, codigoInterno, observacion)).aModelo()
    }

    override suspend fun marcarDescalceRevisado(alertaId: String): Alerta =
        llamar { apiInventario.cambiarEstadoAlerta(alertaId, CambioEstadoAlertaDto(EstadoAlerta.REVISADA)).aModelo() }

    override suspend fun obtenerTablero(): Tablero = llamar { apiInventario.tablero().aModelo() }

    private companion object {
        const val ETIQUETA_LOG = "BYTO"

        /** Códigos del backend que significan "la sesión ya no sirve". */
        val CODIGOS_SESION_INVALIDA = setOf("SIN_SESION", "SESION_INVALIDA", "SESION_EXPIRADA")
    }
}
