package com.byto.inventario.ui.screens.administrador

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoUbicacion
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.domain.ErrorCuenta
import com.byto.inventario.ui.components.IndicadorCarga
import com.byto.inventario.ui.components.MensajeError
import com.byto.inventario.ui.components.TituloSeccion
import com.byto.inventario.ui.components.textoRes
import com.byto.inventario.ui.theme.BYTOTheme
import kotlinx.coroutines.launch

/**
 * P20 Editar cuenta (EFT, solo Administrador).
 * @param alTerminar la cuenta ya no existe (solicitud rechazada): volver a la lista.
 */
@Composable
fun PantallaEditarCuenta(
    alTerminar: () -> Unit,
    alSinConexion: () -> Unit,
    alSinSesion: () -> Unit,
    viewModel: EditarCuentaViewModel = viewModel(factory = FabricaViewModels.Factory)
) {
    val estado by viewModel.estado.collectAsState()
    val avisos = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()

    LaunchedEffect(estado.irASinConexion) {
        if (estado.irASinConexion) {
            viewModel.navegacionSinConexionRealizada()
            alSinConexion()
        }
    }
    LaunchedEffect(estado.sinSesion) { if (estado.sinSesion) alSinSesion() }
    LaunchedEffect(estado.cerrar) { if (estado.cerrar) alTerminar() }

    // Avisos de un solo uso. Se lanzan aparte para que mensajeMostrado() no los cancele.
    val textoAviso = estado.mensaje?.let { stringResource(it.textoRes()) }
    LaunchedEffect(textoAviso) {
        if (textoAviso != null) {
            viewModel.mensajeMostrado()
            alcance.launch { avisos.showSnackbar(textoAviso) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        when {
            estado.cargando -> IndicadorCarga()
            estado.error || estado.cuenta == null -> Text(
                stringResource(R.string.error_carga),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
            else -> FormularioCuenta(
                estado = estado,
                cuenta = estado.cuenta!!,
                acciones = AccionesCuenta(
                    alternarTienda = viewModel::alternarTienda,
                    elegirBodega = viewModel::elegirBodega,
                    alternarConsulta = viewModel::alternarConsulta,
                    aprobar = viewModel::aprobar,
                    guardar = viewModel::guardar,
                    reactivar = viewModel::reactivar,
                    pedirRechazar = viewModel::pedirRechazar,
                    pedirDesactivar = viewModel::pedirDesactivar,
                    pedirPinTemporal = viewModel::pedirPinTemporal
                )
            )
        }
        SnackbarHost(avisos, modifier = Modifier.align(Alignment.BottomCenter))
    }

    val cuenta = estado.cuenta
    if (estado.confirmar != null && cuenta != null) {
        DialogoConfirmar(estado.confirmar!!, cuenta.id, viewModel::confirmar, viewModel::cancelarConfirmacion)
    }
    estado.pinTemporal?.let { pin ->
        DialogoPinTemporal(cuenta?.id.orEmpty(), pin, viewModel::pinMostrado)
    }
}

/** Todas las acciones del formulario juntas, para no pasar nueve parámetros sueltos. */
private class AccionesCuenta(
    val alternarTienda: (String) -> Unit,
    val elegirBodega: (String) -> Unit,
    val alternarConsulta: (String) -> Unit,
    val aprobar: () -> Unit,
    val guardar: () -> Unit,
    val reactivar: () -> Unit,
    val pedirRechazar: () -> Unit,
    val pedirDesactivar: () -> Unit,
    val pedirPinTemporal: () -> Unit
)

@Composable
private fun FormularioCuenta(estado: EstadoEditarCuenta, cuenta: Cuenta, acciones: AccionesCuenta) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            // animateContentSize: al aparecer o desaparecer secciones, el resto se acomoda suavemente.
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DatosCuenta(cuenta)

        if (estado.llevaUbicaciones) {
            when (cuenta.perfil) {
                Perfil.OPERADOR -> SeccionTiendas(estado, acciones.alternarTienda)
                Perfil.ENCARGADO_BODEGA -> SeccionBodega(estado, acciones.elegirBodega, acciones.alternarConsulta)
                else -> Unit
            }
        } else if (cuenta.perfil == Perfil.GERENTE) {
            Text(stringResource(R.string.cuenta_gerente_todas), style = MaterialTheme.typography.bodyLarge)
        }

        Botones(estado, cuenta, acciones)
    }
}

@Composable
private fun DatosCuenta(cuenta: Cuenta) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(cuenta.id, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                ChipEstadoCuenta(cuenta.estado)
            }
            Text(cuenta.etiqueta, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(cuenta.perfil.textoRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (cuenta.solicitaRestablecimiento) {
                Text(stringResource(R.string.cuenta_pidio_pin), color = MaterialTheme.colorScheme.primary)
            }
            if (cuenta.debeCambiarPin) {
                Text(stringResource(R.string.cuenta_tiene_pin_temporal), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SeccionTiendas(estado: EstadoEditarCuenta, alternar: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TituloSeccion(stringResource(R.string.cuenta_tiendas_titulo))
        estado.tiendas.forEach { tienda ->
            FilaCasilla(tienda, marcada = tienda.id in estado.tiendasElegidas, alTocar = { alternar(tienda.id) })
        }
        MensajeError(estado.errorUbicaciones?.let { stringResource(it.textoRes()) })
    }
}

@Composable
private fun SeccionBodega(estado: EstadoEditarCuenta, elegirBodega: (String) -> Unit, alternarConsulta: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TituloSeccion(stringResource(R.string.cuenta_bodega_titulo))
        estado.bodegas.forEach { bodega ->
            FilaOpcion(bodega, elegida = bodega.id == estado.bodegaElegida, alElegir = { elegirBodega(bodega.id) })
        }
        MensajeError(estado.errorUbicaciones?.let { stringResource(it.textoRes()) })

        TituloSeccion(stringResource(R.string.cuenta_consulta_titulo), Modifier.padding(top = 12.dp))
        val tiendas = estado.tiendasDeLaBodega
        Text(
            stringResource(if (tiendas.isEmpty()) R.string.cuenta_elige_bodega else R.string.cuenta_consulta_ayuda),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        tiendas.forEach { tienda ->
            FilaCasilla(tienda, marcada = tienda.id in estado.consultaElegidas, alTocar = { alternarConsulta(tienda.id) })
        }
    }
}

/** Toda la fila es la casilla (≥ 48 dp); TalkBack la lee como casilla con su texto. */
@Composable
private fun FilaCasilla(ubicacion: Ubicacion, marcada: Boolean, alTocar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = marcada, role = Role.Checkbox, onValueChange = { alTocar() }),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = marcada, onCheckedChange = null)
        Text(textoUbicacion(ubicacion), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
}

/** Toda la fila es el botón de opción (≥ 48 dp): solo se elige una bodega. */
@Composable
private fun FilaOpcion(ubicacion: Ubicacion, elegida: Boolean, alElegir: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = elegida, role = Role.RadioButton, onClick = alElegir),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = elegida, onClick = null)
        Text(textoUbicacion(ubicacion), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun textoUbicacion(u: Ubicacion): String =
    stringResource(if (u.activa) R.string.cuenta_ubicacion_fila else R.string.cuenta_ubicacion_inactiva, u.id, u.nombre)

/** Los botones dependen del estado de la cuenta (when sobre EstadoCuenta). */
@Composable
private fun Botones(estado: EstadoEditarCuenta, cuenta: Cuenta, acciones: AccionesCuenta) {
    val habilitados = !estado.enviando
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Indicador mientras se espera al servidor (y los botones quedan deshabilitados).
        AnimatedVisibility(visible = estado.enviando) {
            CircularProgressIndicator(Modifier.padding(8.dp))
        }
        when (cuenta.estado) {
            EstadoCuenta.PENDIENTE -> {
                BotonPrincipal(R.string.cuenta_boton_aprobar, habilitados, acciones.aprobar)
                BotonPeligro(R.string.cuenta_boton_rechazar, habilitados, acciones.pedirRechazar)
            }
            EstadoCuenta.ACTIVO -> {
                if (estado.llevaUbicaciones) BotonPrincipal(R.string.cuenta_boton_guardar, habilitados, acciones.guardar)
                OutlinedButton(
                    onClick = acciones.pedirPinTemporal,
                    enabled = habilitados,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.cuenta_boton_pin)) }
                BotonPeligro(R.string.cuenta_boton_desactivar, habilitados, acciones.pedirDesactivar)
            }
            EstadoCuenta.INACTIVO -> BotonPrincipal(R.string.cuenta_boton_reactivar, habilitados, acciones.reactivar)
        }
    }
}

@Composable
private fun BotonPrincipal(texto: Int, habilitado: Boolean, alTocar: () -> Unit) {
    Button(onClick = alTocar, enabled = habilitado, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(texto))
    }
}

/** Acción delicada: texto en color de error, además de pedir confirmación. */
@Composable
private fun BotonPeligro(texto: Int, habilitado: Boolean, alTocar: () -> Unit) {
    OutlinedButton(
        onClick = alTocar,
        enabled = habilitado,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) { Text(stringResource(texto)) }
}

@Composable
private fun DialogoConfirmar(accion: ConfirmacionCuenta, id: String, alConfirmar: () -> Unit, alCancelar: () -> Unit) {
    val (titulo, texto) = when (accion) {
        ConfirmacionCuenta.RECHAZAR -> R.string.cuenta_confirmar_rechazar_titulo to R.string.cuenta_confirmar_rechazar_texto
        ConfirmacionCuenta.DESACTIVAR -> R.string.cuenta_confirmar_desactivar_titulo to R.string.cuenta_confirmar_desactivar_texto
        ConfirmacionCuenta.PIN_TEMPORAL -> R.string.cuenta_confirmar_pin_titulo to R.string.cuenta_confirmar_pin_texto
    }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(stringResource(titulo, id)) },
        text = { Text(stringResource(texto), style = MaterialTheme.typography.bodyLarge) },
        confirmButton = { TextButton(onClick = alConfirmar) { Text(stringResource(R.string.cuenta_confirmar_si)) } },
        dismissButton = { TextButton(onClick = alCancelar) { Text(stringResource(R.string.cuenta_confirmar_no)) } }
    )
}

/**
 * El PIN temporal se muestra una sola vez y en grande. No se puede cerrar tocando fuera:
 * así no se pierde por un toque accidental antes de anotarlo.
 */
@Composable
private fun DialogoPinTemporal(id: String, pin: String, alCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.pin_temporal_titulo, id)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    pin,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.pin_temporal_texto), style = MaterialTheme.typography.bodyLarge)
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text(stringResource(R.string.pin_temporal_entendido)) } }
    )
}

private fun ErrorCuenta.textoRes(): Int = when (this) {
    ErrorCuenta.TIENDAS_OBLIGATORIAS -> R.string.error_tiendas_obligatorias
    ErrorCuenta.BODEGA_OBLIGATORIA -> R.string.error_bodega_obligatoria
}

private fun MensajeCuenta.textoRes(): Int = when (this) {
    MensajeCuenta.APROBADA -> R.string.cuenta_mensaje_aprobada
    MensajeCuenta.GUARDADA -> R.string.cuenta_mensaje_guardada
    MensajeCuenta.DESACTIVADA -> R.string.cuenta_mensaje_desactivada
    MensajeCuenta.REACTIVADA -> R.string.cuenta_mensaje_reactivada
    MensajeCuenta.ERROR_SERVIDOR -> R.string.cuenta_mensaje_error
}

@Preview(showBackground = true)
@Composable
private fun EditarCuentaPreview() {
    val tiendas = listOf(
        Ubicacion("T-CC-1", "BYTO Concepción Centro", TipoUbicacion.TIENDA, "B-CC-1", true),
        Ubicacion("T-CC-3", "BYTO Concepción Sur", TipoUbicacion.TIENDA, "B-CC-1", false)
    )
    val cuenta = Cuenta("OP-003", "Operario Concepción (solicitud)", Perfil.OPERADOR, EstadoCuenta.PENDIENTE,
        emptyList(), emptyList(), debeCambiarPin = false, solicitaRestablecimiento = false)
    BYTOTheme {
        FormularioCuenta(
            EstadoEditarCuenta(cargando = false, cuenta = cuenta, tiendas = tiendas, errorUbicaciones = ErrorCuenta.TIENDAS_OBLIGATORIAS),
            cuenta,
            AccionesCuenta({}, {}, {}, {}, {}, {}, {}, {}, {})
        )
    }
}
