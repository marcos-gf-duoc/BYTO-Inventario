package com.byto.inventario.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.byto.inventario.R
import com.byto.inventario.data.model.Feriado
import com.byto.inventario.data.model.ProximoFeriado
import com.byto.inventario.domain.Feriados
import com.byto.inventario.ui.theme.BYTOTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "martes 8 de diciembre" en español de Chile. */
private val FORMATO_DIA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CL"))

/**
 * Tarjeta de la API externa de feriados (inicio del Encargado y del Gerente).
 * - Si el feriado está a 7 días o menos, se destaca y avisa que hay que reponer antes
 *   (texto + color, nunca solo color).
 * - Si el dato viene del respaldo guardado, lo dice. Siempre indica la fuente de los datos.
 * - Aparece con una animación cuando llega la respuesta, sin mover el resto de golpe.
 *
 * @param proximo null = aún no hay dato (o no hay ninguno guardado).
 * @param noDisponible la consulta terminó sin dato: se muestra un aviso discreto.
 */
@Composable
fun TarjetaFeriado(proximo: ProximoFeriado?, noDisponible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = proximo != null || noDisponible, enter = fadeIn() + expandVertically(), modifier = modifier) {
        if (proximo == null) {
            Text(
                stringResource(R.string.feriado_no_disponible),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@AnimatedVisibility
        }
        val cercano = Feriados.esCercano(proximo.diasFaltantes)
        val colores = if (cercano) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
        } else {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
        }
        Card(
            // mergeDescendants: TalkBack lee la tarjeta completa de una vez.
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            colors = colores,
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_calendario), contentDescription = null, modifier = Modifier.size(24.dp))
                    Text(
                        stringResource(R.string.feriado_titulo),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(proximo.feriado.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${textoDias(proximo.diasFaltantes)} · ${FORMATO_DIA.format(proximo.feriado.fecha).replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.bodyLarge
                )
                if (cercano) {
                    Text(stringResource(R.string.feriado_aviso_reponer), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                if (proximo.desdeCopia) {
                    Text(stringResource(R.string.feriado_copia), style = MaterialTheme.typography.bodySmall)
                }
                Text(stringResource(R.string.feriado_fuente), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun textoDias(dias: Long): String = when (dias) {
    0L -> stringResource(R.string.feriado_hoy)
    1L -> stringResource(R.string.feriado_manana)
    else -> pluralStringResource(R.plurals.feriado_en_dias, dias.toInt(), dias.toInt())
}

@Preview(showBackground = true)
@Composable
private fun TarjetaFeriadoPreview() {
    BYTOTheme {
        TarjetaFeriado(
            ProximoFeriado(Feriado(LocalDate.of(2026, 12, 8), "Inmaculada Concepción"), 1, desdeCopia = true),
            noDisponible = false
        )
    }
}
