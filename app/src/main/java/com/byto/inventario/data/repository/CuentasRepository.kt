package com.byto.inventario.data.repository

import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.FiltroCuentas

import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.Usuario

/**
 * Contrato de las cuentas de usuario (microservicio de usuarios). Separado de
 * InventarioRepository porque es otro microservicio, con otra responsabilidad.
 *
 * - Sin sesión: registro y recuperación de PIN (P21, P22).
 * - Con sesión: la propia cuenta (perfil y PIN, P23 y P24).
 * - Administrador: gestión de cuentas (P19, P20).
 * Todas pueden lanzar [SinConexionException] o [ReglaNegocioException] (y sus subclases).
 */
interface CuentasRepository {

    // ---------- Sin sesión ----------

    /**
     * POST /usuarios/registro: crea una cuenta PENDIENTE. Devuelve la cuenta con el ID asignado.
     * Los PIN solo viajan al servidor; no se guardan en la app.
     */
    suspend fun registrar(perfil: Perfil, etiqueta: String, pin: String, pinConfirmacion: String): Cuenta

    /** POST /usuarios/recuperacion: pide un PIN temporal. No revela si el ID existe. */
    suspend fun solicitarRecuperacion(usuarioId: String)

    // ---------- La propia cuenta (con sesión) ----------

    /** PUT /perfil: cambia la etiqueta visible. Devuelve el usuario actualizado. */
    suspend fun editarEtiqueta(etiqueta: String): Usuario

    /** PUT /perfil/pin: cambia el PIN (pide el actual). Devuelve el usuario actualizado. */
    suspend fun cambiarPin(pinActual: String, pinNuevo: String, pinConfirmacion: String): Usuario

    // ---------- Administrador ----------

    /** GET /usuarios?estado= o ?solicitudesPin=true */
    suspend fun listarCuentas(filtro: FiltroCuentas): List<Cuenta>

    /** GET /usuarios/{id} */
    suspend fun obtenerCuenta(id: String): Cuenta

    /**
     * PUT /usuarios/{id}: aprobar (PENDIENTE → ACTIVO), desactivar, reactivar o cambiar ubicaciones.
     * @param ubicacionesIds tiendas del Operador o la bodega del Encargado.
     * @param ubicacionesConsultaIds tiendas que consulta el Encargado.
     */
    suspend fun actualizarCuenta(
        id: String,
        estado: EstadoCuenta,
        ubicacionesIds: List<String>,
        ubicacionesConsultaIds: List<String>
    ): Cuenta

    /** DELETE /usuarios/{id}: rechaza (borra) una solicitud pendiente. */
    suspend fun rechazarSolicitud(id: String)

    /** POST /usuarios/{id}/pin-temporal: devuelve el PIN temporal, que se muestra una sola vez. */
    suspend fun generarPinTemporal(id: String): String
}
