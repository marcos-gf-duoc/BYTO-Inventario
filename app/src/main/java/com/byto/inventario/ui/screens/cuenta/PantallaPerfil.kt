package com.byto.inventario.ui.screens.cuenta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.ui.components.MensajeError
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.font.FontWeight
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.Usuario
import com.byto.inventario.ui.components.textoDeError
import com.byto.inventario.ui.components.textoRes
import kotlinx.coroutines.launch

/** P23 Mi perfil (EFT): datos de la cuenta, cambio de descripción y acceso a cambiar el PIN. */
@Composable
fun PantallaPerfil(
    alCambiarPin: () -> Unit,
    alSinConexion: () -> Unit,
    alSinSesion: () -> Unit,
    viewModel: PerfilViewModel = viewModel(factory = FabricaViewModels.Factory)
) {
    val estado by viewModel.estado.collectAsState()
    val avisos = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()

    LaunchedEffect(estado.sinSesion) { if (estado.sinSesion) alSinSesion() }
    LaunchedEffect(estado.irASinConexion) {
        if (estado.irASinConexion) {
            viewModel.navegacionSinConexionRealizada()
            alSinConexion()
        }
    }
    val textoAviso = when (estado.mensaje) {
        MensajePerfil.GUARDADO -> stringResource(R.string.perfil_guardado)
        MensajePerfil.ERROR -> stringResource(R.string.error_servidor_cuenta)
        null -> null
    }
    LaunchedEffect(textoAviso) {
        if (textoAviso != null) {
            viewModel.mensajeMostrado()
            alcance.launch { avisos.showSnackbar(textoAviso) }
        }
    }

    val usuario = estado.usuario ?: return
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DatosUsuario(usuario)
            Column {
                OutlinedTextField(
                    value = estado.etiqueta,
                    onValueChange = viewModel::cambiarEtiqueta,
                    label = { Text(stringResource(R.string.registro_etiqueta)) },
                    supportingText = { Text(stringResource(R.string.registro_etiqueta_ayuda)) },
                    singleLine = true,
                    enabled = !estado.guardando,
                    isError = estado.error != null,
                    modifier = Modifier.fillMaxWidth()
                )
                MensajeError(textoDeError(estado.error))
            }
            BotonEnviar(
                stringResource(R.string.perfil_guardar), estado.guardando,
                estado.hayCambios && estado.error == null && !estado.guardando, viewModel::guardar
            )
            OutlinedButton(onClick = alCambiarPin, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.perfil_cambiar_pin))
            }
        }
        SnackbarHost(avisos, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun DatosUsuario(usuario: Usuario) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(usuario.id, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(usuario.etiqueta, style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(usuario.perfil.textoRes()), color = MaterialTheme.colorScheme.onSurfaceVariant)
            val ubicaciones = (usuario.ubicacionesIds + usuario.ubicacionesConsultaIds).distinct()
            Text(
                when {
                    usuario.perfil == Perfil.GERENTE -> stringResource(R.string.perfil_todas_ubicaciones)
                    ubicaciones.isEmpty() -> stringResource(R.string.perfil_sin_ubicaciones)
                    else -> stringResource(R.string.perfil_ubicaciones, ubicaciones.joinToString(", "))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
