package com.byto.inventario.ui.screens.administrador

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.byto.inventario.R
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.FiltroCuentas

@StringRes
fun EstadoCuenta.textoRes(): Int = when (this) {
    EstadoCuenta.PENDIENTE -> R.string.estado_cuenta_pendiente
    EstadoCuenta.ACTIVO -> R.string.estado_cuenta_activo
    EstadoCuenta.INACTIVO -> R.string.estado_cuenta_inactivo
}

@StringRes
fun FiltroCuentas.textoRes(): Int = when (this) {
    FiltroCuentas.PENDIENTES -> R.string.filtro_cuentas_pendientes
    FiltroCuentas.SOLICITUDES_PIN -> R.string.filtro_cuentas_pin
    FiltroCuentas.ACTIVAS -> R.string.filtro_cuentas_activas
    FiltroCuentas.INACTIVAS -> R.string.filtro_cuentas_inactivas
    FiltroCuentas.TODAS -> R.string.filtro_cuentas_todas
}

/**
 * Etiqueta con el estado de una cuenta. El estado va siempre en texto (nunca solo color),
 * y al cambiar (por ejemplo, al aprobar) el texto cambia con un fundido.
 */
@Composable
fun ChipEstadoCuenta(estado: EstadoCuenta, modifier: Modifier = Modifier) {
    val (fondo, texto) = when (estado) {
        EstadoCuenta.PENDIENTE -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        EstadoCuenta.ACTIVO -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        EstadoCuenta.INACTIVO -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = fondo, contentColor = texto, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        AnimatedContent(
            targetState = estado,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "estadoCuenta"
        ) { actual ->
            Text(
                text = stringResource(actual.textoRes()),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
