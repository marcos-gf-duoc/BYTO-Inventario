package com.byto.inventario.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.byto.inventario.R
import com.byto.inventario.domain.ErrorCampo
import com.byto.inventario.domain.ValidacionFormulariosCuenta

/**
 * Encabezado de las pantallas que no llevan la barra principal (registro, recuperación,
 * cambio obligatorio de PIN): título y, si corresponde, botón Volver de 48 dp.
 * @param alVolver null = sin botón (por ejemplo, el cambio obligatorio de PIN).
 */
@Composable
fun EncabezadoSimple(titulo: String, alVolver: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (alVolver != null) {
            IconButton(onClick = alVolver) {
                Icon(painterResource(R.drawable.ic_volver), contentDescription = stringResource(R.string.accion_volver))
            }
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            // heading: TalkBack permite saltar de título en título.
            modifier = Modifier
                .padding(start = if (alVolver == null) 16.dp else 4.dp)
                .semantics { heading() }
        )
    }
}

/**
 * Campo de PIN: oculta los dígitos, abre el teclado numérico y muestra su error debajo
 * (ícono + texto). El filtrado a 6 dígitos lo hace el ViewModel.
 */
@Composable
fun CampoPin(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    error: ErrorCampo?,
    habilitado: Boolean,
    modifier: Modifier = Modifier,
    ultimo: Boolean = false,
    alTerminar: () -> Unit = {}
) {
    Column(modifier) {
        OutlinedTextField(
            value = valor,
            onValueChange = alCambiar,
            label = { Text(etiqueta) },
            singleLine = true,
            enabled = habilitado,
            isError = error != null,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = if (ultimo) ImeAction.Done else ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onDone = { alTerminar() }),
            modifier = Modifier.fillMaxWidth()
        )
        MensajeError(textoDeError(error))
    }
}

/** Texto de cada error de campo (strings.xml); null = sin error. */
@Composable
fun textoDeError(error: ErrorCampo?): String? = when (error) {
    null -> null
    ErrorCampo.OBLIGATORIO -> stringResource(R.string.error_campo_obligatorio)
    ErrorCampo.PERFIL_NO_PERMITIDO -> stringResource(R.string.error_perfil_no_permitido)
    ErrorCampo.ETIQUETA_CORTA -> stringResource(R.string.error_etiqueta_corta, ValidacionFormulariosCuenta.ETIQUETA_MIN)
    ErrorCampo.ETIQUETA_LARGA -> stringResource(R.string.error_etiqueta_larga, ValidacionFormulariosCuenta.ETIQUETA_MAX)
    ErrorCampo.PIN_INCOMPLETO -> stringResource(R.string.error_pin_incompleto)
    ErrorCampo.PIN_DEBIL -> stringResource(R.string.error_pin_debil)
    ErrorCampo.PIN_NO_COINCIDE -> stringResource(R.string.error_pin_no_coincide)
    ErrorCampo.PIN_REPETIDO -> stringResource(R.string.error_pin_repetido)
    ErrorCampo.PIN_INCORRECTO -> stringResource(R.string.error_pin_actual_incorrecto)
}
