package com.byto.inventario.ui.screens.cuenta

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.ui.components.MensajeError
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.byto.inventario.ui.components.EncabezadoSimple
import com.byto.inventario.ui.components.textoDeError

/** P22 Recuperar PIN (EFT): pide al Administrador un PIN temporal. */
@Composable
fun PantallaRecuperarPin(
    alVolver: () -> Unit,
    alSinConexion: () -> Unit,
    viewModel: RecuperarPinViewModel = viewModel(factory = FabricaViewModels.Factory)
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(estado.irASinConexion) {
        if (estado.irASinConexion) {
            viewModel.navegacionSinConexionRealizada()
            alSinConexion()
        }
    }
    Column(Modifier.fillMaxSize()) {
        EncabezadoSimple(stringResource(R.string.titulo_p22), alVolver)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.recuperar_instruccion), style = MaterialTheme.typography.bodyLarge)
            Column {
                OutlinedTextField(
                    value = estado.usuarioId,
                    onValueChange = viewModel::cambiarUsuarioId,
                    label = { Text(stringResource(R.string.login_campo_usuario)) },
                    placeholder = { Text(stringResource(R.string.login_ejemplo_usuario)) },
                    singleLine = true,
                    enabled = !estado.enviando,
                    isError = estado.error != null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { viewModel.enviar() }),
                    modifier = Modifier.fillMaxWidth()
                )
                MensajeError(textoDeError(estado.error))
            }
            MensajeError(if (estado.errorGeneral) stringResource(R.string.error_servidor_cuenta) else null)

            // Confirmación animada; TalkBack la lee apenas aparece.
            AnimatedVisibility(visible = estado.enviada, enter = fadeIn() + expandVertically()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.recuperar_enviada), style = MaterialTheme.typography.bodyLarge)
                        OutlinedButton(onClick = alVolver, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.recuperar_volver))
                        }
                    }
                }
            }
        }
        BotonEnviar(
            stringResource(R.string.recuperar_enviar), estado.enviando, !estado.enviando && !estado.enviada,
            viewModel::enviar, Modifier.padding(16.dp)
        )
    }
}
