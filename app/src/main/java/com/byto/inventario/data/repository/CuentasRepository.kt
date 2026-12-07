package com.byto.inventario.data.repository

import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.FiltroCuentas

/**
 * Contrato de las cuentas de usuario (microservicio de usuarios). Separado de
 * InventarioRepository porque es otro microservicio, con otra responsabilidad.
 *
 * Funciones del Administrador (docs/decisiones_ET.md, "Roles y privilegios").
 * Todas pueden lanzar [SinConexionException] o [ReglaNegocioException] (y sus subclases).
 */
interface CuentasRepository {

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
