package com.byto.inventario.ui.screens.cuenta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.domain.ErrorCuenta
import com.byto.inventario.domain.ErroresCuenta
import com.byto.inventario.ui.components.MensajeError
import com.byto.inventario.ui.theme.BYTOTheme

/**
 * P18 Crear cuenta: nombre, correo y contraseña. La pantalla solo dibuja el estado y envía
 * eventos; validar y hablar con el servidor es tarea del [RegistroViewModel].
 *
 * Al crearse la cuenta, el formulario se reemplaza por una confirmación, para que quede
 * claro que ya existe y que se debe volver a iniciar sesión.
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
        estado = estado,
        alCambiarNombre = viewModel::cambiarNombre,
        alCambiarCorreo = viewModel::cambiarCorreo,
        alCambiarPassword = viewModel::cambiarPassword,
        alCambiarConfirmacion = viewModel::cambiarConfirmacion,
        alCrearCuenta = viewModel::crearCuenta,
        alVolver = alVolver
    )
}

@Composable
private fun ContenidoRegistro(
    estado: EstadoRegistro,
    alCambiarNombre: (String) -> Unit,
    alCambiarCorreo: (String) -> Unit,
    alCambiarPassword: (String) -> Unit,
    alCambiarConfirmacion: (String) -> Unit,
    alCrearCuenta: () -> Unit,
    alVolver: () -> Unit
) {
    if (estado.cuentaCreada) {
        ConfirmacionCuentaCreada(nombre = estado.nombreCreado.orEmpty(), alVolver = alVolver)
        return
    }

    // El formulario se desplaza (el teclado tapa parte de la pantalla); el botón queda fijo abajo.
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.registro_titulo),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 24.dp)
            )
            Text(
                text = stringResource(R.string.registro_instruccion),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Cada campo lleva su error justo debajo, con ícono y texto (nunca solo color).
            Column {
                OutlinedTextField(
                    value = estado.nombre,
                    onValueChange = alCambiarNombre,
                    label = { Text(stringResource(R.string.registro_campo_nombre)) },
                    placeholder = { Text(stringResource(R.string.registro_ejemplo_nombre)) },
                    singleLine = true,
                    enabled = !estado.creando,
                    isError = estado.errores.nombre != null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                MensajeError(textoDeErrorCuenta(estado.errores.nombre))
            }
            Column {
                OutlinedTextField(
                    value = estado.correo,
                    onValueChange = alCambiarCorreo,
                    label = { Text(stringResource(R.string.registro_campo_correo)) },
                    placeholder = { Text(stringResource(R.string.login_ejemplo_correo)) },
                    singleLine = true,
                    enabled = !estado.creando,
                    isError = estado.errores.correo != null,
                    // Teclado de correo (muestra la @) y sin mayúsculas ni autocorrección.
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                MensajeError(textoDeErrorCuenta(estado.errores.correo))
            }
            Column {
                OutlinedTextField(
                    value = estado.password,
                    onValueChange = alCambiarPassword,
                    label = { Text(stringResource(R.string.registro_campo_password)) },
                    singleLine = true,
                    enabled = !estado.creando,
                    isError = estado.errores.password != null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                MensajeError(textoDeErrorCuenta(estado.errores.password))
            }
            Column {
                OutlinedTextField(
                    value = estado.confirmacion,
                    onValueChange = alCambiarConfirmacion,
                    label = { Text(stringResource(R.string.registro_campo_confirmacion)) },
                    singleLine = true,
                    enabled = !estado.creando,
                    isError = estado.errores.confirmacion != null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    // "Listo" en el teclado hace lo mismo que el botón.
                    keyboardActions = KeyboardActions(onDone = { alCrearCuenta() }),
                    modifier = Modifier.fillMaxWidth()
                )
                MensajeError(textoDeErrorCuenta(estado.errores.confirmacion))
            }
            MensajeError(if (estado.errorGeneral) stringResource(R.string.registro_error_general) else null)

            Text(
                text = stringResource(R.string.registro_ayuda),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = alVolver, enabled = !estado.creando) {
                Text(stringResource(R.string.registro_volver))
            }
        }

        Button(
            onClick = alCrearCuenta,
            enabled = estado.puedeCrear,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(min = 56.dp)
        ) {
            if (estado.creando) {
                CircularProgressIndicator(modifier = Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp)
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.registro_creando), style = MaterialTheme.typography.titleMedium)
            } else {
                Text(stringResource(R.string.registro_crear), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Pantalla de éxito: la cuenta ya existe y solo queda iniciar sesión con ella. */
@Composable
private fun ConfirmacionCuentaCreada(nombre: String, alVolver: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.registro_creada_titulo),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 48.dp)
            )
            Text(
                text = stringResource(R.string.registro_creada_detalle, nombre),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Button(
            onClick = alVolver,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(min = 56.dp)
        ) {
            Text(stringResource(R.string.registro_ir_login), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ContenidoRegistroPreview() {
    BYTOTheme {
        ContenidoRegistro(
            estado = EstadoRegistro(
                nombre = "Ana Pérez",
                correo = "ana@ejemplo.cl",
                password = "secreto1",
                confirmacion = "secreto2",
                errores = ErroresCuenta(confirmacion = ErrorCuenta.CONFIRMACION_DISTINTA)
            ),
            alCambiarNombre = {},
            alCambiarCorreo = {},
            alCambiarPassword = {},
            alCambiarConfirmacion = {},
            alCrearCuenta = {},
            alVolver = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfirmacionCuentaCreadaPreview() {
    BYTOTheme {
        ContenidoRegistro(
            estado = EstadoRegistro(nombreCreado = "Ana Pérez"),
            alCambiarNombre = {},
            alCambiarCorreo = {},
            alCambiarPassword = {},
            alCambiarConfirmacion = {},
            alCrearCuenta = {},
            alVolver = {}
        )
    }
}
