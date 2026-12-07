package com.byto.inventario.ui.screens.cuenta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.ui.components.MensajeError
import androidx.activity.compose.BackHandler
import com.byto.inventario.ui.components.CampoPin
import com.byto.inventario.ui.components.EncabezadoSimple

/**
 * P24 Cambiar PIN (EFT).
 * @param alTerminar el PIN se cambió: seguir al inicio (obligatorio) o volver al perfil.
 * @param alAbandonar solo en el cambio obligatorio: "atrás" cierra la sesión y vuelve al login.
 */
@Composable
fun PantallaCambiarPin(
    alTerminar: () -> Unit,
    alVolver: () -> Unit,
    alAbandonar: () -> Unit,
    alSinConexion: () -> Unit,
    alSinSesion: () -> Unit,
    viewModel: CambiarPinViewModel = viewModel(factory = FabricaViewModels.Factory)
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(estado.sinSesion) { if (estado.sinSesion) alSinSesion() }
    LaunchedEffect(estado.listo) { if (estado.listo) alTerminar() }
    LaunchedEffect(estado.irASinConexion) {
        if (estado.irASinConexion) {
            viewModel.navegacionSinConexionRealizada()
            alSinConexion()
        }
    }
    // Con un PIN temporal no se puede seguir usando la app sin cambiarlo.
    BackHandler(enabled = estado.obligatorio) { alAbandonar() }

    Column(Modifier.fillMaxSize()) {
        EncabezadoSimple(stringResource(R.string.titulo_p24), if (estado.obligatorio) null else alVolver)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.obligatorio) {
                Text(
                    stringResource(R.string.cambiar_pin_obligatorio),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            val habilitado = !estado.enviando
            CampoPin(
                estado.actual, viewModel::cambiarActual,
                stringResource(if (estado.obligatorio) R.string.cambiar_pin_actual_temporal else R.string.cambiar_pin_actual),
                estado.errores.actual, habilitado
            )
            CampoPin(estado.nuevo, viewModel::cambiarNuevo, stringResource(R.string.cambiar_pin_nuevo), estado.errores.nuevo, habilitado)
            CampoPin(
                estado.confirmacion, viewModel::cambiarConfirmacion, stringResource(R.string.cambiar_pin_confirmacion),
                estado.errores.confirmacion, habilitado, ultimo = true, alTerminar = viewModel::guardar
            )
            MensajeError(if (estado.errorGeneral) stringResource(R.string.error_servidor_cuenta) else null)
        }
        BotonEnviar(
            stringResource(R.string.cambiar_pin_guardar), estado.enviando, estado.puedeGuardar,
            viewModel::guardar, Modifier.padding(16.dp)
        )
    }
}
