package com.byto.ms.inventario.seguridad;

import com.byto.ms.inventario.excepcion.SinPermisoException;
import com.byto.ms.inventario.modelo.Enums.Perfil;
import com.byto.ms.inventario.modelo.Enums.TipoUbicacion;
import com.byto.ms.inventario.modelo.Ubicacion;

import java.util.HashSet;
import java.util.Set;

/**
 * Qué puede hacer cada perfil sobre el inventario (docs/decisiones_ET.md, "Roles y privilegios").
 * Es la misma regla que domain/Permisos de la app, pero aquí es la autoridad: la app solo
 * oculta botones; el servidor es el que realmente impide la acción (403).
 */
public final class Permisos {

    private Permisos() {
    }

    /** El Gerente ve todas; Operador y Encargado, las suyas (trabajo + consulta); el Administrador, ninguna. */
    public static boolean veTodas(UsuarioSesion u) {
        return u.perfil() == Perfil.GERENTE;
    }

    public static Set<String> ubicacionesPropias(UsuarioSesion u) {
        Set<String> ids = new HashSet<>(u.ubicacionesIds());
        ids.addAll(u.ubicacionesConsultaIds());
        return ids;
    }

    /** ¿Puede consultar el inventario, las alertas y el historial de esa ubicación? */
    public static boolean puedeConsultar(UsuarioSesion u, String ubicacionId) {
        if (u.perfil() == Perfil.ADMINISTRADOR) return false;
        return veTodas(u) || ubicacionesPropias(u).contains(ubicacionId);
    }

    /** Solo el Operador registra movimientos, y solo en sus tiendas (que esté activa se revisa aparte). */
    public static boolean puedeRegistrarEn(UsuarioSesion u, Ubicacion ubicacion) {
        return u.perfil() == Perfil.OPERADOR
                && ubicacion.getTipo() == TipoUbicacion.TIENDA
                && u.ubicacionesIds().contains(ubicacion.getId());
    }

    /** El Encargado declara reposiciones en las tiendas que abastece su bodega. */
    public static boolean puedeDeclararReposicionEn(UsuarioSesion u, String tiendaId) {
        return u.perfil() == Perfil.ENCARGADO_BODEGA && u.ubicacionesConsultaIds().contains(tiendaId);
    }

    /** Marcar un descalce como revisado: Encargado (sus ubicaciones) o Gerente. */
    public static boolean puedeRevisarDescalceEn(UsuarioSesion u, String ubicacionId) {
        return veTodas(u) || (u.perfil() == Perfil.ENCARGADO_BODEGA && ubicacionesPropias(u).contains(ubicacionId));
    }

    /** Lanza 403 si la condición no se cumple. */
    public static void exigir(boolean permitido) {
        if (!permitido) {
            throw new SinPermisoException("SIN_PERMISO", "Tu perfil no permite esta acción.");
        }
    }

    /** Lanza 403 si el perfil no está entre los permitidos. */
    public static void exigirPerfil(UsuarioSesion u, Perfil... permitidos) {
        for (Perfil p : permitidos) {
            if (u.perfil() == p) return;
        }
        throw new SinPermisoException("SIN_PERMISO", "Tu perfil no permite esta acción.");
    }
}
