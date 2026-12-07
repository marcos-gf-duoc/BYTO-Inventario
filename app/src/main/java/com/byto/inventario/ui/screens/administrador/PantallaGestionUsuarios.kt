package com.byto.inventario.ui.screens.administrador

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.ui.components.IndicadorCarga
import com.byto.inventario.ui.components.textoRes
import com.byto.inventario.ui.theme.BYTOTheme

/** P19 Gestión de usuarios (EFT, solo Administrador). Tocar una cuenta abre P20. */
@Composable
fun PantallaGestionUsuarios(
    alAbrirCuenta: (String) -> Unit,
    alSinConexion: () -> Unit,
    alSinSesion: () -> Unit,
    viewModel: GestionUsuariosViewModel = viewModel(factory = FabricaViewModels.Factory)
) {
    val estado by viewModel.estado.collectAsState()

    LaunchedEffect(Unit) { viewModel.alMostrarse() }
    LaunchedEffect(estado.irASinConexion) {
        if (estado.irASinConexion) {
            viewModel.navegacionSinConexionRealizada()
            alSinConexion()
        }
    }
    LaunchedEffect(estado.sinSesion) {
        if (estado.sinSesion) alSinSesion()
    }

    ContenidoGestionUsuarios(estado, viewModel::cambiarFiltro, alAbrirCuenta)
}

@Composable
private fun ContenidoGestionUsuarios(
    estado: EstadoGestionUsuarios,
    alElegirFiltro: (FiltroCuentas) -> Unit,
    alAbrirCuenta: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "filtros") { Filtros(estado.filtro, alElegirFiltro) }
        when {
            estado.cargando -> item(key = "carga") { IndicadorCarga() }
            estado.error -> item(key = "error") {
                Text(stringResource(R.string.error_carga), color = MaterialTheme.colorScheme.error)
            }
            estado.cuentas.isEmpty() -> item(key = "vacio") {
                Text(stringResource(R.string.cuentas_vacio), style = MaterialTheme.typography.bodyLarge)
            }
            // animateItem: las tarjetas entran, salen y se reordenan con animación al cambiar el filtro.
            else -> items(estado.cuentas, key = { it.id }) { cuenta ->
                TarjetaCuenta(cuenta, alTocar = { alAbrirCuenta(cuenta.id) }, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun Filtros(elegido: FiltroCuentas, alElegir: (FiltroCuentas) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FiltroCuentas.entries.forEach { filtro ->
            val activo = filtro == elegido
            FilterChip(
                selected = activo,
                onClick = { alElegir(filtro) },
                label = { Text(stringResource(filtro.textoRes())) },
                leadingIcon = if (activo) {
                    {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
        }
    }
}

/**
 * Tarjeta tocable de al menos 72 dp. Una Card con onClick junta sus textos para TalkBack:
 * lee "OP-003, Operario Concepción, Operador, Pendiente" de una vez, estado incluido.
 */
@Composable
private fun TarjetaCuenta(cuenta: Cuenta, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = alTocar,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(cuenta.id, style = MaterialTheme.typography.titleMedium)
                Text(cuenta.etiqueta, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(cuenta.perfil.textoRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (cuenta.solicitaRestablecimiento) {
                    Text(
                        stringResource(R.string.cuenta_pidio_pin),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            ChipEstadoCuenta(cuenta.estado, Modifier.padding(start = 8.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GestionUsuariosPreview() {
    BYTOTheme {
        ContenidoGestionUsuarios(
            EstadoGestionUsuarios(
                cargando = false,
                cuentas = listOf(
                    Cuenta("OP-003", "Operario Concepción (solicitud)", Perfil.OPERADOR, EstadoCuenta.PENDIENTE,
                        emptyList(), emptyList(), debeCambiarPin = false, solicitaRestablecimiento = false),
                    Cuenta("OP-001", "Operario Santiago", Perfil.OPERADOR, EstadoCuenta.ACTIVO,
                        listOf("T-ST-1"), emptyList(), debeCambiarPin = false, solicitaRestablecimiento = true)
                )
            ),
            alElegirFiltro = {}, alAbrirCuenta = {}
        )
    }
}
