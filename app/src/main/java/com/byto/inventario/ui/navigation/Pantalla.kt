package com.byto.inventario.ui.navigation

import androidx.annotation.StringRes
import com.byto.inventario.R
import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.data.model.Perfil

/**
 * Las pantallas de la app (P00 a P24). EFT: P18 a P20 son del Administrador; P21 a P24, de la propia cuenta. Cada una tiene:
 * - [ruta]: el texto que usa Navigation Compose para identificarla (como una URL interna).
 * - [codigo]: el código del diseño (P00…P17), útil para conversar sobre ella.
 * - [titulo]: el título visible, desde strings.xml.
 * - [patron]: la ruta con sus argumentos, tal como se registra en el NavHost.
 *   Por ejemplo "detalle_producto/{codigoInterno}": al navegar, {codigoInterno}
 *   se reemplaza por un valor real ("detalle_producto/DE-03").
 *   Si la pantalla no recibe argumentos, el patrón es igual a la ruta.
 */
enum class Pantalla(
    val ruta: String,
    val codigo: String,
    @param:StringRes val titulo: Int,
    val patron: String = ruta
) {
    SPLASH("splash", "P00", R.string.titulo_p00),
    LOGIN("login", "P01", R.string.titulo_p01),
    SELECCION_UBICACION("seleccion_ubicacion", "P02", R.string.titulo_p02),
    INICIO_OPERADOR("inicio_operador", "P03", R.string.titulo_p03),
    INICIO_ENCARGADO("inicio_encargado", "P04", R.string.titulo_p04),
    INICIO_GERENTE("inicio_gerente", "P05", R.string.titulo_p05),
    // "?estado=" es opcional: sin él, el inventario se abre sin filtro.
    INVENTARIO("inventario", "P06", R.string.titulo_p06, "inventario?estado={estado}"),
    DETALLE_PRODUCTO("detalle_producto", "P07", R.string.titulo_p07, "detalle_producto/{codigoInterno}"),
    BUSCAR_CODIGO("buscar_codigo", "P08", R.string.titulo_p08),
    REGISTRAR_MOVIMIENTO(
        "registrar_movimiento", "P09", R.string.titulo_p09, "registrar_movimiento/{codigoInterno}"
    ),
    // Recibe el ID del movimiento y, opcionales, los IDs de sus alertas separados por comas.
    CONFIRMACION_MOVIMIENTO(
        "confirmacion_movimiento", "P10", R.string.titulo_p10,
        "confirmacion_movimiento/{movimientoId}?generadas={generadas}&actualizadas={actualizadas}&cerradas={cerradas}"
    ),
    ALERTAS("alertas", "P11", R.string.titulo_p11),
    DECLARAR_REPOSICION("declarar_reposicion", "P12", R.string.titulo_p12),
    HISTORIAL("historial", "P13", R.string.titulo_p13),
    ADMINISTRAR_UBICACIONES("administrar_ubicaciones", "P14", R.string.titulo_p14),
    EXPORTAR_REPORTE("exportar_reporte", "P15", R.string.titulo_p15),
    SIN_CONEXION("sin_conexion", "P16", R.string.titulo_p16),
    // Nueva en E2 (sin mockup): se abre desde P08 y le devuelve el código leído.
    ESCANEAR_CODIGO("escanear_codigo", "P17", R.string.titulo_p17),
    // EFT: Administrador. "?filtro=" es opcional (P18 abre la lista ya filtrada).
    INICIO_ADMINISTRADOR("inicio_administrador", "P18", R.string.titulo_p18),
    GESTION_USUARIOS("gestion_usuarios", "P19", R.string.titulo_p19, "gestion_usuarios?filtro={filtro}"),
    EDITAR_CUENTA("editar_cuenta", "P20", R.string.titulo_p20, "editar_cuenta/{usuarioId}"),
    // EFT: la propia cuenta. "?obligatorio=true" = cambio de PIN temporal al ingresar.
    REGISTRO("registro", "P21", R.string.titulo_p21),
    RECUPERAR_PIN("recuperar_pin", "P22", R.string.titulo_p22),
    PERFIL("perfil", "P23", R.string.titulo_p23),
    CAMBIAR_PIN("cambiar_pin", "P24", R.string.titulo_p24, "cambiar_pin?obligatorio={obligatorio}");

    companion object {
        // Nombres de los argumentos, compartidos por las rutas y los ViewModels que los leen.
        const val ARG_ESTADO = "estado"
        const val ARG_CODIGO_INTERNO = "codigoInterno"
        const val ARG_MOVIMIENTO_ID = "movimientoId"
        const val ARG_GENERADAS = "generadas"
        const val ARG_ACTUALIZADAS = "actualizadas"
        const val ARG_CERRADAS = "cerradas"
        const val ARG_FILTRO = "filtro"
        const val ARG_USUARIO_ID = "usuarioId"
        const val ARG_OBLIGATORIO = "obligatorio"

        /** Clave con la que P17 deja el código leído para que P08 lo recoja al volver. */
        const val RESULTADO_CODIGO_ESCANEADO = "codigoEscaneado"

        /** Busca la pantalla a partir del patrón que informa el NavController. */
        fun desdeRuta(patron: String?): Pantalla? = entries.find { it.patron == patron }

        /** Ruta al inventario, opcionalmente con un filtro de estado ya aplicado. */
        fun rutaInventario(estado: EstadoStock? = null): String =
            if (estado == null) INVENTARIO.ruta else "${INVENTARIO.ruta}?$ARG_ESTADO=${estado.name}"

        /** Ruta al detalle de un producto en la ubicación activa. */
        fun rutaDetalle(codigoInterno: String): String = "${DETALLE_PRODUCTO.ruta}/$codigoInterno"

        /** Ruta para registrar un movimiento de un producto en la ubicación activa. */
        fun rutaRegistrar(codigoInterno: String): String = "${REGISTRAR_MOVIMIENTO.ruta}/$codigoInterno"

        /** Ruta a la confirmación: "confirmacion_movimiento/MOV-0007?generadas=ALE-0008&actualizadas=&cerradas=". */
        fun rutaConfirmacion(
            movimientoId: String,
            generadas: List<String>,
            actualizadas: List<String>,
            cerradas: List<String>
        ): String = "${CONFIRMACION_MOVIMIENTO.ruta}/$movimientoId" +
            "?$ARG_GENERADAS=${generadas.joinToString(",")}" +
            "&$ARG_ACTUALIZADAS=${actualizadas.joinToString(",")}" +
            "&$ARG_CERRADAS=${cerradas.joinToString(",")}"

        /** Gestión de usuarios con un filtro ya aplicado: "gestion_usuarios?filtro=PENDIENTES". */
        fun rutaGestionUsuarios(filtro: FiltroCuentas): String = "${GESTION_USUARIOS.ruta}?$ARG_FILTRO=${filtro.name}"

        fun rutaEditarCuenta(usuarioId: String): String = "${EDITAR_CUENTA.ruta}/$usuarioId"

        fun rutaCambiarPin(obligatorio: Boolean): String = "${CAMBIAR_PIN.ruta}?$ARG_OBLIGATORIO=$obligatorio"

        /** Pantallas sin barras: aún no hay sesión, o no se puede usar la app. */
        val sinBarras = setOf(SPLASH, LOGIN, SELECCION_UBICACION, SIN_CONEXION, REGISTRO, RECUPERAR_PIN, CAMBIAR_PIN)

        /**
         * Barra superior, pero sin barra inferior: formularios a pantalla completa (como en el
         * mockup) y el escáner, que necesita todo el espacio para la cámara.
         */
        val sinBarraInferior = setOf(
            REGISTRAR_MOVIMIENTO, ESCANEAR_CODIGO,
            // El Administrador no trabaja con inventario: sus pantallas no llevan la barra de secciones.
            INICIO_ADMINISTRADOR, GESTION_USUARIOS, EDITAR_CUENTA, ADMINISTRAR_UBICACIONES,
            // Mi perfil es para todos los perfiles (también el Administrador, que no tiene secciones).
            PERFIL
        )

        /** Pantallas del Administrador: la barra superior muestra su ID y no ofrece cambiar de ubicación. */
        val delAdministrador = setOf(INICIO_ADMINISTRADOR, GESTION_USUARIOS, EDITAR_CUENTA, ADMINISTRAR_UBICACIONES)

        /** Sin flecha "Volver": P10 es un resultado final; se sale con sus botones (o con "atrás"). */
        // get(): se calcula al leerlo, así no importa que [raices] se declare más abajo.
        val sinFlechaVolver: Set<Pantalla> get() = raices + CONFIRMACION_MOVIMIENTO

        /** Pantallas raíz de la barra inferior: no muestran flecha "Volver". */
        val raices = setOf(INICIO_OPERADOR, INICIO_ENCARGADO, INICIO_GERENTE, INICIO_ADMINISTRADOR, INVENTARIO, ALERTAS, HISTORIAL)

        /** Cada perfil tiene su propio inicio. */
        fun inicioDe(perfil: Perfil?): Pantalla = when (perfil) {
            Perfil.OPERADOR -> INICIO_OPERADOR
            Perfil.ENCARGADO_BODEGA -> INICIO_ENCARGADO
            Perfil.GERENTE -> INICIO_GERENTE
            Perfil.ADMINISTRADOR -> INICIO_ADMINISTRADOR
            // Sin sesión no hay inicio posible: se vuelve al login.
            null -> LOGIN
        }
    }
}
