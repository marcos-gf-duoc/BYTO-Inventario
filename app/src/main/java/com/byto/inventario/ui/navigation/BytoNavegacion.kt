package com.byto.inventario.ui.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.byto.inventario.R
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.domain.Permisos
import com.byto.inventario.ui.components.AvisoCopiaLocal
import com.byto.inventario.ui.screens.administrador.PantallaEditarCuenta
import com.byto.inventario.ui.screens.cuenta.PantallaCambiarPin
import com.byto.inventario.ui.screens.cuenta.PantallaPerfil
import com.byto.inventario.ui.screens.cuenta.PantallaRecuperarPin
import com.byto.inventario.ui.screens.cuenta.PantallaRegistro
import com.byto.inventario.ui.screens.administrador.PantallaGestionUsuarios
import com.byto.inventario.ui.screens.administrador.PantallaInicioAdministrador
import com.byto.inventario.ui.components.BarraInferior
import com.byto.inventario.ui.components.BarraSuperior
import com.byto.inventario.ui.components.SeccionInferior
import com.byto.inventario.ui.screens.alertas.PantallaAlertas
import com.byto.inventario.ui.screens.buscar.PantallaBuscarCodigo
import com.byto.inventario.ui.screens.detalle.PantallaDetalleProducto
import com.byto.inventario.ui.screens.escaner.PantallaEscanearCodigo
import com.byto.inventario.ui.screens.exportar.PantallaExportarReporte
import com.byto.inventario.ui.screens.historial.PantallaHistorial
import com.byto.inventario.ui.screens.inicio.PantallaInicioEncargado
import com.byto.inventario.ui.screens.inicio.PantallaInicioGerente
import com.byto.inventario.ui.screens.inicio.PantallaInicioOperador
import com.byto.inventario.ui.screens.inventario.PantallaInventario
import com.byto.inventario.ui.screens.login.PantallaLogin
import com.byto.inventario.ui.screens.movimiento.PantallaConfirmacion
import com.byto.inventario.ui.screens.movimiento.PantallaRegistrarMovimiento
import com.byto.inventario.ui.screens.reposicion.PantallaDeclararReposicion
import com.byto.inventario.ui.screens.seleccion.PantallaSeleccionUbicacion
import com.byto.inventario.ui.screens.sinconexion.PantallaSinConexion
import com.byto.inventario.ui.screens.splash.PantallaSplash
import com.byto.inventario.ui.screens.ubicaciones.PantallaAdministrarUbicaciones

/**
 * Raíz de la interfaz: barras superior e inferior más el NavHost, que cambia
 * la pantalla del centro según la ruta actual.
 */
@Composable
fun BytoNavegacion(
    navController: NavHostController = rememberNavController(),
    sesionViewModel: SesionViewModel = viewModel(factory = FabricaViewModels.Factory)
) {
    val usuario by sesionViewModel.usuarioActivo.collectAsState()
    val ubicacion by sesionViewModel.ubicacionActiva.collectAsState()
    val usandoCopiaLocal by sesionViewModel.usandoCopiaLocal.collectAsState()

    // Pantalla visible: se recalcula cada vez que se navega.
    val entradaActual by navController.currentBackStackEntryAsState()
    val pantallaActual = Pantalla.desdeRuta(entradaActual?.destination?.route)
    val inicio = Pantalla.inicioDe(usuario?.perfil)
    // null = la pantalla actual no lleva barras (login, selección, sin conexión).
    val pantallaConBarras = pantallaActual?.takeIf { it !in Pantalla.sinBarras }

    // Título que una pantalla define en tiempo de ejecución (P07 usa el nombre del producto).
    // Se guarda junto al id de su entrada en la pila, para no mostrarlo en otra pantalla.
    var tituloDinamico by remember { mutableStateOf<Pair<String, String>?>(null) }
    // Lo mismo para el subtítulo (P11 muestra "EB-001 · 7 abiertas").
    var subtituloDinamico by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Íconos de la barra de estado (hora, batería): blancos sobre la barra morada,
    // oscuros sobre el fondo claro de login, selección y sin conexión.
    // SideEffect aplica el cambio después de cada redibujo; no es parte del dibujo de Compose.
    val ventana = LocalActivity.current?.window
    val vista = LocalView.current
    SideEffect {
        if (ventana != null) {
            WindowCompat.getInsetsController(ventana, vista).isAppearanceLightStatusBars =
                pantallaConBarras == null
        }
    }

    // Accesos de los inicios: Inventario, Alertas e Historial se abren igual que desde la
    // barra inferior; el resto se apila encima del inicio (y muestra la flecha "Volver").
    val abrir: (Pantalla) -> Unit = { destino ->
        if (destino in Pantalla.raices) {
            navegarComoSeccion(navController, destino.ruta, inicio)
        } else {
            navController.navigate(destino.ruta)
        }
    }
    val irASinConexion = { navController.navigate(Pantalla.SIN_CONEXION.ruta) }

    // Después del login (o del cambio obligatorio de PIN): el Administrador no elige ubicación
    // y va directo a su inicio; los demás eligen dónde trabajar.
    val continuarTrasIngresar = {
        val usuarioActual = sesionViewModel.usuarioActivo.value
        if (Permisos.necesitaElegirUbicacion(usuarioActual)) {
            navController.navegarLimpiandoPila(Pantalla.SELECCION_UBICACION)
        } else {
            navController.navegarLimpiandoPila(Pantalla.inicioDe(usuarioActual?.perfil))
        }
    }
    val irALogin = { navController.navegarLimpiandoPila(Pantalla.LOGIN) }

    // Si la sesión se cierra sola (por ejemplo, el backend avisó que el token venció) mientras
    // se usa una pantalla con barras, se vuelve al login. LaunchedEffect se ejecuta cada vez
    // que cambia el usuario, no en cada redibujo.
    val hayPantallaConBarras = pantallaConBarras != null
    LaunchedEffect(usuario == null) {
        if (usuario == null && hayPantallaConBarras) irALogin()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (pantallaConBarras != null) {
                BarraSuperior(
                    titulo = tituloDinamico?.takeIf { it.first == entradaActual?.id }?.second
                        ?: stringResource(pantallaConBarras.titulo),
                    // Subtítulo según la pantalla, como en los mockups.
                    subtitulo = subtituloDinamico?.takeIf { it.first == entradaActual?.id }?.second
                        ?: when (pantallaConBarras) {
                            Pantalla.INICIO_GERENTE -> stringResource(R.string.subtitulo_todas_ubicaciones)
                            Pantalla.DETALLE_PRODUCTO -> stringResource(R.string.detalle_subtitulo)
                            // En el registro importa quién y dónde: "T-ST-1 · OP-001".
                            Pantalla.REGISTRAR_MOVIMIENTO, Pantalla.CONFIRMACION_MOVIMIENTO ->
                                if (ubicacion != null && usuario != null) "${ubicacion?.id} · ${usuario?.id}" else null
                            // Pantallas del Administrador: no hay ubicación activa, solo quién administra.
                            in Pantalla.delAdministrador, Pantalla.PERFIL -> usuario?.id
                            // Alertas e Historial abarcan todas las ubicaciones del usuario: mientras cargan, su ID.
                            Pantalla.ALERTAS, Pantalla.HISTORIAL -> usuario?.id
                            // Quién exporta (como en el mockup: "GE-001").
                            Pantalla.EXPORTAR_REPORTE -> usuario?.id
                            // Quién declara y desde dónde: "EB-001 · Bodega Regional Santiago".
                            Pantalla.DECLARAR_REPOSICION ->
                                if (ubicacion != null && usuario != null) "${usuario?.id} · ${ubicacion?.nombre}" else null
                            else -> ubicacion?.let { "${it.id} · ${it.nombre}" }
                        },
                    alCambiarUbicacion = if (Permisos.necesitaElegirUbicacion(usuario)) {
                        { navController.navigate(Pantalla.SELECCION_UBICACION.ruta) }
                    } else {
                        null
                    },
                    alCerrarSesion = {
                        sesionViewModel.cerrarSesion()
                        navController.navegarLimpiandoPila(Pantalla.LOGIN)
                    },
                    alVolver = if (pantallaConBarras in Pantalla.sinFlechaVolver) null else {
                        { navController.navigateUp() }
                    },
                    alAbrirPerfil = if (pantallaConBarras == Pantalla.PERFIL) null else {
                        { navController.navigate(Pantalla.PERFIL.ruta) }
                    }
                )
            }
        },
        bottomBar = {
            if (pantallaConBarras != null && pantallaConBarras !in Pantalla.sinBarraInferior) {
                BarraInferior(
                    seleccionada = seccionDe(pantallaConBarras),
                    alElegir = { seccion -> irASeccion(navController, seccion, inicio) }
                )
            }
        }
    ) { innerPadding ->
      // Column: el aviso de copia local queda bajo la barra superior y empuja el contenido.
      Column(Modifier.padding(innerPadding)) {
        AvisoCopiaLocal(visible = usandoCopiaLocal && pantallaConBarras != null)
        NavHost(
            navController = navController,
            startDestination = Pantalla.SPLASH.ruta,
            modifier = Modifier.weight(1f),
            // Transiciones entre pantallas: al avanzar, la nueva entra desde la derecha;
            // al volver ("pop"), la anterior regresa desde la izquierda. Así se entiende
            // hacia dónde se movió la persona. Son cortas para no hacer esperar.
            enterTransition = { fadeIn(tween(DURACION_TRANSICION)) + slideInHorizontally(tween(DURACION_TRANSICION)) { it / 8 } },
            exitTransition = { fadeOut(tween(DURACION_TRANSICION)) + slideOutHorizontally(tween(DURACION_TRANSICION)) { -it / 8 } },
            popEnterTransition = { fadeIn(tween(DURACION_TRANSICION)) + slideInHorizontally(tween(DURACION_TRANSICION)) { -it / 8 } },
            popExitTransition = { fadeOut(tween(DURACION_TRANSICION)) + slideOutHorizontally(tween(DURACION_TRANSICION)) { it / 8 } }
        ) {
            composable(Pantalla.SPLASH.ruta) {
                PantallaSplash(
                    alTerminar = { navController.navegarLimpiandoPila(Pantalla.LOGIN) }
                )
            }
            composable(Pantalla.LOGIN.ruta) {
                PantallaLogin(
                    // Con PIN temporal, primero hay que cambiarlo; si no, se sigue al inicio.
                    alIngresar = {
                        if (sesionViewModel.usuarioActivo.value?.debeCambiarPin == true) {
                            navController.navigate(Pantalla.rutaCambiarPin(obligatorio = true))
                        } else {
                            continuarTrasIngresar()
                        }
                    },
                    alCrearCuenta = { navController.navigate(Pantalla.REGISTRO.ruta) },
                    alRecuperarPin = { navController.navigate(Pantalla.RECUPERAR_PIN.ruta) },
                    alSinConexion = irASinConexion
                )
            }
            composable(Pantalla.SELECCION_UBICACION.ruta) {
                PantallaSeleccionUbicacion(
                    // Al entrar al inicio se borra la pila: "atrás" no vuelve al login ni a la selección.
                    alElegir = { perfil -> navController.navegarLimpiandoPila(Pantalla.inicioDe(perfil)) },
                    alVolver = { navController.navigateUp() },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(Pantalla.INICIO_OPERADOR.ruta) {
                PantallaInicioOperador(
                    alAbrir = abrir,
                    alVerInventario = { estadoStock ->
                        navegarComoSeccion(navController, Pantalla.rutaInventario(estadoStock), inicio)
                    },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(Pantalla.INICIO_ENCARGADO.ruta) {
                PantallaInicioEncargado(alAbrir = abrir, alSinConexion = irASinConexion, alSinSesion = irALogin)
            }
            composable(Pantalla.INICIO_GERENTE.ruta) {
                PantallaInicioGerente(alAbrir = abrir, alSinConexion = irASinConexion, alSinSesion = irALogin)
            }
            composable(
                route = Pantalla.INVENTARIO.patron,
                // El filtro es opcional: puede no venir (null).
                arguments = listOf(
                    navArgument(Pantalla.ARG_ESTADO) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                PantallaInventario(
                    alAbrirDetalle = { codigo -> navController.navigate(Pantalla.rutaDetalle(codigo)) },
                    alBuscarPorCodigo = { navController.navigate(Pantalla.BUSCAR_CODIGO.ruta) },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(
                route = Pantalla.DETALLE_PRODUCTO.patron,
                arguments = listOf(navArgument(Pantalla.ARG_CODIGO_INTERNO) { type = NavType.StringType })
            ) { entrada ->
                PantallaDetalleProducto(
                    alConocerNombre = { nombre -> tituloDinamico = entrada.id to nombre },
                    alRegistrar = { codigo -> navController.navigate(Pantalla.rutaRegistrar(codigo)) },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(
                route = Pantalla.REGISTRAR_MOVIMIENTO.patron,
                arguments = listOf(navArgument(Pantalla.ARG_CODIGO_INTERNO) { type = NavType.StringType })
            ) {
                PantallaRegistrarMovimiento(
                    alRegistrado = { datos ->
                        navController.navigate(
                            Pantalla.rutaConfirmacion(datos.movimientoId, datos.generadas, datos.actualizadas, datos.cerradas)
                        ) {
                            // Saca P09 de la pila: "atrás" desde P10 no vuelve al formulario ya enviado.
                            popUpTo(Pantalla.REGISTRAR_MOVIMIENTO.patron) { inclusive = true }
                        }
                    },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(
                route = Pantalla.CONFIRMACION_MOVIMIENTO.patron,
                arguments = listOf(
                    navArgument(Pantalla.ARG_MOVIMIENTO_ID) { type = NavType.StringType },
                    navArgument(Pantalla.ARG_GENERADAS) { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument(Pantalla.ARG_ACTUALIZADAS) { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument(Pantalla.ARG_CERRADAS) { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) {
                PantallaConfirmacion(
                    alRegistrarOtro = { codigo ->
                        // P09 nuevo (con el stock actualizado) en lugar de P10.
                        navController.navigate(Pantalla.rutaRegistrar(codigo)) {
                            popUpTo(Pantalla.CONFIRMACION_MOVIMIENTO.patron) { inclusive = true }
                        }
                    },
                    alVolverInventario = { navegarComoSeccion(navController, Pantalla.rutaInventario(), inicio) },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(Pantalla.BUSCAR_CODIGO.ruta) { entrada ->
                // P17 deja aquí el código leído (en el "savedStateHandle" de esta entrada de la pila).
                // getStateFlow lo vuelve observable: cuando llega un código, P08 se redibuja y lo usa.
                val codigoEscaneado by entrada.savedStateHandle
                    .getStateFlow<String?>(Pantalla.RESULTADO_CODIGO_ESCANEADO, null)
                    .collectAsState()
                PantallaBuscarCodigo(
                    codigoEscaneado = codigoEscaneado,
                    // Se borra apenas se usa, para no repetir la búsqueda al volver de otra pantalla.
                    alUsarCodigoEscaneado = { entrada.savedStateHandle[Pantalla.RESULTADO_CODIGO_ESCANEADO] = null },
                    alEscanear = { navController.navigate(Pantalla.ESCANEAR_CODIGO.ruta) },
                    alVerDetalle = { codigo -> navController.navigate(Pantalla.rutaDetalle(codigo)) },
                    alRegistrar = { codigo -> navController.navigate(Pantalla.rutaRegistrar(codigo)) },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(Pantalla.ESCANEAR_CODIGO.ruta) {
                PantallaEscanearCodigo(
                    alLeerCodigo = { codigo ->
                        // Entrega el código a la pantalla anterior (P08) y vuelve a ella.
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set(Pantalla.RESULTADO_CODIGO_ESCANEADO, codigo)
                        navController.popBackStack()
                    },
                    alEscribirCodigo = { navController.popBackStack() }
                )
            }
            composable(Pantalla.ALERTAS.ruta) { entrada ->
                PantallaAlertas(
                    alConocerSubtitulo = { texto -> subtituloDinamico = entrada.id to texto },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(Pantalla.HISTORIAL.ruta) { entrada ->
                PantallaHistorial(
                    alConocerSubtitulo = { texto -> subtituloDinamico = entrada.id to texto },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(Pantalla.ADMINISTRAR_UBICACIONES.ruta) { entrada ->
                PantallaAdministrarUbicaciones(
                    alConocerSubtitulo = { texto -> subtituloDinamico = entrada.id to texto },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            // ---------- Administrador (EFT) ----------
            composable(Pantalla.INICIO_ADMINISTRADOR.ruta) {
                PantallaInicioAdministrador(
                    alAbrirUsuarios = { filtro -> navController.navigate(Pantalla.rutaGestionUsuarios(filtro)) },
                    alAbrirUbicaciones = { navController.navigate(Pantalla.ADMINISTRAR_UBICACIONES.ruta) },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(
                route = Pantalla.GESTION_USUARIOS.patron,
                arguments = listOf(
                    navArgument(Pantalla.ARG_FILTRO) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                PantallaGestionUsuarios(
                    alAbrirCuenta = { id -> navController.navigate(Pantalla.rutaEditarCuenta(id)) },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(Pantalla.EDITAR_CUENTA.patron) {
                PantallaEditarCuenta(
                    alTerminar = { navController.popBackStack() },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            // ---------- Cuenta propia (EFT) ----------
            composable(Pantalla.REGISTRO.ruta) {
                PantallaRegistro(alVolver = { navController.popBackStack() }, alSinConexion = irASinConexion)
            }
            composable(Pantalla.RECUPERAR_PIN.ruta) {
                PantallaRecuperarPin(alVolver = { navController.popBackStack() }, alSinConexion = irASinConexion)
            }
            composable(Pantalla.PERFIL.ruta) {
                PantallaPerfil(
                    alCambiarPin = { navController.navigate(Pantalla.rutaCambiarPin(obligatorio = false)) },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(
                route = Pantalla.CAMBIAR_PIN.patron,
                arguments = listOf(
                    navArgument(Pantalla.ARG_OBLIGATORIO) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entrada ->
                val obligatorio = entrada.arguments?.getString(Pantalla.ARG_OBLIGATORIO).toBoolean()
                PantallaCambiarPin(
                    alTerminar = { if (obligatorio) continuarTrasIngresar() else navController.popBackStack() },
                    alVolver = { navController.popBackStack() },
                    alAbandonar = {
                        sesionViewModel.cerrarSesion()
                        navController.navegarLimpiandoPila(Pantalla.LOGIN)
                    },
                    alSinConexion = irASinConexion,
                    alSinSesion = irALogin
                )
            }
            composable(Pantalla.EXPORTAR_REPORTE.ruta) {
                PantallaExportarReporte(alSinConexion = irASinConexion, alSinSesion = irALogin)
            }
            composable(Pantalla.DECLARAR_REPOSICION.ruta) {
                PantallaDeclararReposicion(alSinConexion = irASinConexion, alSinSesion = irALogin)
            }
            composable(Pantalla.SIN_CONEXION.ruta) {
                // popBackStack vuelve a la pantalla que falló, y esta repite su carga.
                PantallaSinConexion(alReintentar = { navController.popBackStack() })
            }
        }
      }
    }
}

/** Duración de las transiciones entre pantallas, en milisegundos. */
private const val DURACION_TRANSICION = 250

/** Navega a [pantalla] borrando toda la pila, para que "atrás" no regrese a lo anterior. */
private fun NavHostController.navegarLimpiandoPila(pantalla: Pantalla) {
    navigate(pantalla.ruta) {
        popUpTo(graph.id) { inclusive = true }
    }
}

/** Qué ítem de la barra inferior se resalta en cada pantalla. */
private fun seccionDe(pantalla: Pantalla?): SeccionInferior? = when (pantalla) {
    Pantalla.INICIO_OPERADOR, Pantalla.INICIO_ENCARGADO, Pantalla.INICIO_GERENTE -> SeccionInferior.INICIO
    // Herramienta del Gerente que se abre desde su inicio (así aparece en los mockups).
    Pantalla.EXPORTAR_REPORTE -> SeccionInferior.INICIO
    // Detalle y búsqueda trabajan sobre el inventario, así que mantienen esa sección resaltada.
    Pantalla.INVENTARIO, Pantalla.DETALLE_PRODUCTO, Pantalla.BUSCAR_CODIGO, Pantalla.ESCANEAR_CODIGO,
    Pantalla.CONFIRMACION_MOVIMIENTO -> SeccionInferior.INVENTARIO
    // Declarar una reposición crea una alerta, así que se resalta esa sección (como en el mockup).
    Pantalla.ALERTAS, Pantalla.DECLARAR_REPOSICION -> SeccionInferior.ALERTAS
    Pantalla.HISTORIAL -> SeccionInferior.HISTORIAL
    else -> null
}

/**
 * Navegación de la barra inferior:
 * - popUpTo(inicio): no se acumulan pantallas al saltar entre secciones; "atrás" vuelve al inicio.
 * - launchSingleTop: tocar la sección actual no la abre dos veces.
 * No se usa saveState/restoreState a propósito: así cada sección vuelve a cargar sus datos
 * (el stock pudo cambiar) y nunca se restaura una pantalla de otra ubicación o sesión.
 */
private fun irASeccion(navController: NavHostController, seccion: SeccionInferior, inicio: Pantalla) {
    val destino = when (seccion) {
        SeccionInferior.INICIO -> inicio
        SeccionInferior.INVENTARIO -> Pantalla.INVENTARIO
        SeccionInferior.ALERTAS -> Pantalla.ALERTAS
        SeccionInferior.HISTORIAL -> Pantalla.HISTORIAL
    }
    navegarComoSeccion(navController, destino.ruta, inicio)
}

/** Navega a una pantalla raíz con las reglas de la barra inferior (ver [irASeccion]). */
private fun navegarComoSeccion(navController: NavHostController, ruta: String, inicio: Pantalla) {
    navController.navigate(ruta) {
        popUpTo(inicio.ruta)
        launchSingleTop = true
    }
}
