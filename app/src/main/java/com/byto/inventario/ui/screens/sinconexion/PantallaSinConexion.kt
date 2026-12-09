package com.byto.inventario.ui.screens.sinconexion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.data.repository.FallaConexion
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.ui.theme.BYTOTheme

/** P16 Sin conexión. [alReintentar] vuelve a la pantalla anterior, que repite su carga. */
@Composable
fun PantallaSinConexion(
    alReintentar: () -> Unit,
    viewModel: SinConexionViewModel = viewModel(factory = FabricaViewModels.Factory)
) {
    val cortada by viewModel.conexionSimuladaCortada.collectAsState()
    ContenidoSinConexion(
        conexionSimuladaCortada = cortada,
        falla = viewModel.falla,
        alReintentar = alReintentar,
        alMantenerTitulo = viewModel::alternarConexionSimulada
    )
}

@Composable
private fun ContenidoSinConexion(
    conexionSimuladaCortada: Boolean,
    falla: FallaConexion?,
    alReintentar: () -> Unit,
    alMantenerTitulo: () -> Unit
) {
    // Box + Column con scroll: queda centrado y, con letra grande, se puede desplazar.
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            // Ícono dentro de un círculo lila. Decorativo: el título dice lo mismo en texto.
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sin_conexion),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
            }
            Text(
                text = stringResource(R.string.titulo_p16),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                // Interruptor oculto de la demo, igual que en el login.
                modifier = Modifier.pointerInput(Unit) {
                    detectTapGestures(onLongPress = { alMantenerTitulo() })
                }
            )
            Text(
                text = stringResource(R.string.sin_conexion_mensaje),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (conexionSimuladaCortada) {
                Text(
                    text = stringResource(R.string.demo_sin_conexion_activa),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            } else if (falla != null) {
                // Con el corte simulado no hubo una falla real: el detalle solo se muestra si la hubo.
                DetalleFalla(falla)
            }
            Button(
                onClick = alReintentar,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(stringResource(R.string.sin_conexion_reintentar))
            }
        }
    }
}

/**
 * Qué microservicio falló y qué revisar. Ícono + texto (nunca solo color); TalkBack lo lee
 * al aparecer. Entra con una animación corta, porque es información que llega con la pantalla.
 */
@Composable
private fun DetalleFalla(falla: FallaConexion) {
    // Estado que parte oculto y pide mostrarse: así la animación de entrada corre al abrir P16.
    val aparicion = remember { MutableTransitionState(false).apply { targetState = true } }
    val textoFalla = when (falla) {
        FallaConexion.USUARIOS_NO_RESPONDE -> R.string.sin_conexion_falla_usuarios
        FallaConexion.INVENTARIO_NO_RESPONDE -> R.string.sin_conexion_falla_inventario
        FallaConexion.INVENTARIO_SIN_USUARIOS -> R.string.sin_conexion_falla_inventario_sin_usuarios
    }
    AnimatedVisibility(visibleState = aparicion, enter = fadeIn() + expandVertically()) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp))
                .padding(12.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_advertencia),
                contentDescription = null, // Decorativo: el texto explica la falla.
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(textoFalla),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = stringResource(R.string.sin_conexion_sugerencia),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ContenidoSinConexionPreview() {
    BYTOTheme {
        ContenidoSinConexion(
            conexionSimuladaCortada = false,
            falla = FallaConexion.INVENTARIO_NO_RESPONDE,
            alReintentar = {},
            alMantenerTitulo = {}
        )
    }
}
