package com.byto.inventario.data.remote

import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.repository.ErrorByto
import com.byto.inventario.data.repository.AccionSugerida

/**
 * Cuentas de usuario en el microservicio de usuarios (Administrador). Sin copia local:
 * administrar cuentas exige conexión, porque el servidor es quien aplica cada cambio.
 *
 * @param alSesionInvalida igual que en InventarioConCopiaLocal: si el token venció, se cierra
 * la sesión y la app vuelve al login.
 */
class RemoteCuentasRepository(
    private val api: ApiUsuarios,
    private val alSesionInvalida: () -> Unit = {}
) : CuentasRepository {

    private val errores = TraductorErrores()

    /** Traduce los errores y, si la acción sugerida es volver al login, avisa (polimorfismo). */
    private suspend fun <T> llamar(bloque: suspend () -> T): T = try {
        errores.llamar(bloque)
    } catch (e: ErrorByto) {
        if (e.accion == AccionSugerida.VOLVER_AL_LOGIN) alSesionInvalida()
        throw e
    }

    override suspend fun listarCuentas(filtro: FiltroCuentas): List<Cuenta> = llamar {
        val lista = when (filtro) {
            FiltroCuentas.PENDIENTES -> api.cuentas(EstadoCuenta.PENDIENTE.name, null)
            FiltroCuentas.ACTIVAS -> api.cuentas(EstadoCuenta.ACTIVO.name, null)
            FiltroCuentas.INACTIVAS -> api.cuentas(EstadoCuenta.INACTIVO.name, null)
            FiltroCuentas.SOLICITUDES_PIN -> api.cuentas(null, true)
            FiltroCuentas.TODAS -> api.cuentas(null, null)
        }
        lista.map { it.aCuenta() }
    }

    override suspend fun obtenerCuenta(id: String): Cuenta = llamar { api.cuenta(id).aCuenta() }

    override suspend fun actualizarCuenta(
        id: String,
        estado: EstadoCuenta,
        ubicacionesIds: List<String>,
        ubicacionesConsultaIds: List<String>
    ): Cuenta = llamar {
        api.actualizarCuenta(id, ActualizarCuentaDto(estado.name, ubicacionesIds, ubicacionesConsultaIds)).aCuenta()
    }

    override suspend fun rechazarSolicitud(id: String) {
        llamar {
            val respuesta = api.rechazarSolicitud(id)
            // Response<Unit> no lanza HttpException por sí solo: se revisa el código a mano.
            if (!respuesta.isSuccessful) throw retrofit2.HttpException(respuesta)
        }
    }

    override suspend fun generarPinTemporal(id: String): String = llamar { api.generarPinTemporal(id).pinTemporal }
}
