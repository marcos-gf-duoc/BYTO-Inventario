package com.byto.inventario.domain

import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoUbicacion
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.data.model.Usuario

/**
 * Qué puede hacer cada perfil. Se deja en un solo lugar porque lo usan varias pantallas
 * (Detalle P07 y Buscar por código P08) y así la regla no se repite ni se contradice.
 */
object Permisos {

    /**
     * Solo el Operador registra movimientos, y solo en sus propias tiendas activas.
     * Encargado y Gerente ven el detalle en modo de solo consulta.
     */
    fun puedeRegistrarMovimientos(usuario: Usuario?, ubicacion: Ubicacion?): Boolean {
        if (usuario == null || ubicacion == null) return false
        return usuario.perfil == Perfil.OPERADOR &&
            ubicacion.tipo == TipoUbicacion.TIENDA &&
            ubicacion.activa &&
            ubicacion.id in usuario.ubicacionesIds
    }

    /**
     * Marcar un descalce como revisado: el Encargado de bodega o el Gerente
     * (docs/decisiones_E1.md, "Alertas"). El Operador solo las ve.
     */
    fun puedeRevisarDescalces(usuario: Usuario?): Boolean =
        usuario?.perfil == Perfil.ENCARGADO_BODEGA || usuario?.perfil == Perfil.GERENTE

    /**
     * Activar o desactivar tiendas y bodegas: solo el Administrador (EFT, docs/decisiones_ET.md).
     * Es una tarea del sistema, no del negocio; el Gerente ya no la tiene.
     */
    fun puedeAdministrarUbicaciones(usuario: Usuario?): Boolean = usuario?.perfil == Perfil.ADMINISTRADOR

    /** Aprobar registros, asignar ubicaciones, desactivar cuentas y generar PIN temporales. */
    fun puedeAdministrarCuentas(usuario: Usuario?): Boolean = usuario?.perfil == Perfil.ADMINISTRADOR

    /** El Administrador no trabaja en una ubicación: no la elige al ingresar. */
    fun necesitaElegirUbicacion(usuario: Usuario?): Boolean =
        usuario != null && usuario.perfil != Perfil.ADMINISTRADOR
}
