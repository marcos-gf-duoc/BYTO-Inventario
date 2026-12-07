package com.byto.inventario.ui.screens.cuenta

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.byto.inventario.R
import com.byto.inventario.domain.ErrorCuenta
import com.byto.inventario.domain.ValidacionCuenta

/**
 * Traduce un [ErrorCuenta] del dominio al texto que ve la persona (strings.xml).
 *
 * Lo comparten los tres formularios de cuenta (registro, recuperación y perfil): así el
 * mismo problema se explica siempre con las mismas palabras y el texto se escribe una vez.
 *
 * @return el mensaje, o null si el campo no tiene error.
 */
@Composable
fun textoDeErrorCuenta(error: ErrorCuenta?): String? = when (error) {
    ErrorCuenta.NOMBRE_OBLIGATORIO -> stringResource(R.string.cuenta_error_nombre_obligatorio)
    ErrorCuenta.CORREO_OBLIGATORIO -> stringResource(R.string.cuenta_error_correo_obligatorio)
    ErrorCuenta.CORREO_INVALIDO -> stringResource(R.string.cuenta_error_correo_invalido)
    ErrorCuenta.CORREO_DUPLICADO -> stringResource(R.string.cuenta_error_correo_duplicado)
    ErrorCuenta.CORREO_NO_REGISTRADO -> stringResource(R.string.cuenta_error_correo_no_registrado)
    ErrorCuenta.PASSWORD_OBLIGATORIA -> stringResource(R.string.cuenta_error_password_obligatoria)
    ErrorCuenta.PASSWORD_CORTA ->
        stringResource(R.string.cuenta_error_password_corta, ValidacionCuenta.LARGO_MINIMO_PASSWORD)
    ErrorCuenta.PASSWORD_LARGA ->
        stringResource(R.string.cuenta_error_password_larga, ValidacionCuenta.LARGO_MAXIMO_PASSWORD)
    ErrorCuenta.CONFIRMACION_DISTINTA -> stringResource(R.string.cuenta_error_confirmacion)
    ErrorCuenta.CODIGO_OBLIGATORIO -> stringResource(R.string.cuenta_error_codigo_obligatorio)
    ErrorCuenta.CODIGO_INCOMPLETO ->
        stringResource(R.string.cuenta_error_codigo_incompleto, ValidacionCuenta.LARGO_CODIGO)
    ErrorCuenta.CODIGO_RECHAZADO -> stringResource(R.string.cuenta_error_codigo_rechazado)
    ErrorCuenta.PASSWORD_ACTUAL_OBLIGATORIA ->
        stringResource(R.string.cuenta_error_password_actual_obligatoria)
    ErrorCuenta.PASSWORD_ACTUAL_INCORRECTA ->
        stringResource(R.string.cuenta_error_password_actual_incorrecta)
    null -> null
}
