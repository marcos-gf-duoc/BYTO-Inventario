package com.byto.inventario.ui.screens.cuenta

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Botón de envío de los formularios de cuenta: mientras se espera al servidor muestra un
 * indicador animado y queda deshabilitado (evita el doble envío).
 */
@Composable
fun BotonEnviar(texto: String, enviando: Boolean, habilitado: Boolean, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = alTocar,
        enabled = habilitado,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (enviando) {
                CircularProgressIndicator(Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp)
                Text(texto, modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
            } else {
                Text(texto)
            }
        }
    }
}
