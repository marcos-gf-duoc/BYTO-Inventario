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
import com.byto.inventario.data.repository.SinConexionException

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

    /** Traduce los errores de red y HTTP a las excepciones de la app (compartido con las cuentas). */
    private val errores = TraductorErrores()

    private suspend fun <T> llamar(bloque: suspend () -> T): T = errores.llamar(bloque)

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
}
