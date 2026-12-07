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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.ui.components.MensajeError
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.domain.ErrorCampo
import com.byto.inventario.domain.ValidacionFormulariosCuenta
import com.byto.inventario.ui.components.CampoPin
import com.byto.inventario.ui.components.EncabezadoSimple
import com.byto.inventario.ui.components.textoDeError
import com.byto.inventario.ui.components.textoRes
import com.byto.inventario.ui.theme.BYTOTheme

/**
 * P21 Crear cuenta (EFT): perfil, descripción, PIN y su confirmación, cada uno con su error.
 * Al terminar muestra el ID asignado y vuelve al login.
 */
@Composable
fun PantallaRegistro(
    alVolver: () -> Unit,
    alSinConexion: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = FabricaViewModels.Factory)
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(estado.irASinConexion) {
        if (estado.irASinConexion) {
            viewModel.navegacionSinConexionRealizada()
            alSinConexion()
        }
    }
    ContenidoRegistro(
        estado, alVolver,
        viewModel::elegirPerfil, viewModel::cambiarEtiqueta, viewModel::cambiarPin,
        viewModel::cambiarConfirmacion, viewModel::enviar
    )
    // El ID se muestra en un diálogo que no se cierra tocando fuera: hay que anotarlo.
    estado.idAsignado?.let { id ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.registro_enviada_titulo)) },
            text = { Text(stringResource(R.string.registro_enviada_texto, id), style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { TextButton(onClick = alVolver) { Text(stringResource(R.string.registro_entendido)) } }
        )
    }
}

@Composable
private fun ContenidoRegistro(
    estado: EstadoRegistro,
    alVolver: () -> Unit,
    alElegirPerfil: (Perfil) -> Unit,
    alCambiarEtiqueta: (String) -> Unit,
    alCambiarPin: (String) -> Unit,
    alCambiarConfirmacion: (String) -> Unit,
    alEnviar: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        EncabezadoSimple(stringResource(R.string.titulo_p21), alVolver)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.registro_instruccion), style = MaterialTheme.typography.bodyLarge)

            // Perfil: grupo de opciones, toda la fila es tocable (≥ 48 dp).
            Column {
                Text(stringResource(R.string.registro_perfil), style = MaterialTheme.typography.titleMedium)
                ValidacionFormulariosCuenta.perfilesRegistrables.forEach { perfil ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = estado.perfil == perfil,
                                enabled = !estado.enviando,
                                role = Role.RadioButton,
                                onClick = { alElegirPerfil(perfil) }
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = estado.perfil == perfil, onClick = null)
                        Text(stringResource(perfil.textoRes()), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
                    }
                }
                MensajeError(
                    if (estado.errores.perfil == ErrorCampo.OBLIGATORIO) stringResource(R.string.error_perfil_obligatorio)
                    else textoDeError(estado.errores.perfil)
                )
            }

            Column {
                OutlinedTextField(
                    value = estado.etiqueta,
                    onValueChange = alCambiarEtiqueta,
                    label = { Text(stringResource(R.string.registro_etiqueta)) },
                    // Ayuda de privacidad y contador de caracteres, siempre visibles.
                    supportingText = {
                        Text("${stringResource(R.string.registro_etiqueta_ayuda)}  ${estado.etiqueta.trim().length}/${ValidacionFormulariosCuenta.ETIQUETA_MAX}")
                    },
                    singleLine = true,
                    enabled = !estado.enviando,
                    isError = estado.errores.etiqueta != null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                MensajeError(textoDeError(estado.errores.etiqueta))
            }

            CampoPin(estado.pin, alCambiarPin, stringResource(R.string.registro_pin), estado.errores.pin, !estado.enviando)
            CampoPin(
                estado.confirmacion, alCambiarConfirmacion, stringResource(R.string.registro_confirmacion),
                estado.errores.confirmacion, !estado.enviando, ultimo = true, alTerminar = alEnviar
            )
            MensajeError(if (estado.errorGeneral) stringResource(R.string.error_servidor_cuenta) else null)
        }
        BotonEnviar(
            stringResource(R.string.registro_enviar), estado.enviando, estado.puedeEnviar, alEnviar,
            Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RegistroPreview() {
    BYTOTheme {
        ContenidoRegistro(
            EstadoRegistro(etiqueta = "Op", errores = com.byto.inventario.domain.ErroresRegistro(
                perfil = ErrorCampo.OBLIGATORIO, etiqueta = ErrorCampo.ETIQUETA_CORTA, pin = ErrorCampo.PIN_DEBIL)),
            {}, {}, {}, {}, {}, {}
        )
    }
}
