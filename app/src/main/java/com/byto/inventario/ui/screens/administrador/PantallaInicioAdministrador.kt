package com.byto.inventario.ui.screens.administrador

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.byto.inventario.R
import com.byto.inventario.data.model.FiltroCuentas
import com.byto.inventario.di.FabricaViewModels
import com.byto.inventario.ui.components.Acceso
import com.byto.inventario.ui.components.CuadriculaAccesos
import com.byto.inventario.ui.components.IndicadorCarga
import com.byto.inventario.ui.components.TarjetaResumen
import com.byto.inventario.ui.components.TituloSeccion
import com.byto.inventario.ui.theme.BYTOTheme

/**
 * P18 Inicio del Administrador (EFT). Resume las cuentas; cada tarjeta abre la gestión de
 * usuarios con ese filtro ya aplicado.
 */
@Composable
fun PantallaInicioAdministrador(
    alAbrirUsuarios: (FiltroCuentas) -> Unit,
    alAbrirUbicaciones: () -> Unit,
    alSinConexion: () -> Unit,
    alSinSesion: () -> Unit,
    viewModel: InicioAdministradorViewModel = viewModel(factory = FabricaViewModels.Factory)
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

    ContenidoInicioAdministrador(estado, alAbrirUsuarios, alAbrirUbicaciones)
}

@Composable
private fun ContenidoInicioAdministrador(
    estado: EstadoInicioAdministrador,
    alAbrirUsuarios: (FiltroCuentas) -> Unit,
    alAbrirUbicaciones: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.inicio_saludo, estado.administradorId),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        when {
            estado.cargando -> IndicadorCarga()
            estado.error -> Text(stringResource(R.string.error_carga), color = MaterialTheme.colorScheme.error)
            else -> {
                // Dos filas de dos tarjetas. IntrinsicSize.Min: ambas de la misma altura.
                FilaResumen(
                    estado.pendientes, R.string.admin_pendientes, { alAbrirUsuarios(FiltroCuentas.PENDIENTES) },
                    estado.solicitudesPin, R.string.admin_solicitudes_pin, { alAbrirUsuarios(FiltroCuentas.SOLICITUDES_PIN) },
                    destacarPrimera = estado.pendientes > 0, destacarSegunda = estado.solicitudesPin > 0
                )
                FilaResumen(
                    estado.activas, R.string.admin_activas, { alAbrirUsuarios(FiltroCuentas.ACTIVAS) },
                    estado.inactivas, R.string.admin_inactivas, { alAbrirUsuarios(FiltroCuentas.INACTIVAS) }
                )
            }
        }
        TituloSeccion(stringResource(R.string.inicio_accesos))
        CuadriculaAccesos(
            listOf(
                Acceso(stringResource(R.string.acceso_gestion_usuarios), R.drawable.ic_persona) {
                    alAbrirUsuarios(FiltroCuentas.TODAS)
                },
                Acceso(stringResource(R.string.acceso_ubicaciones), R.drawable.ic_ubicacion, alAbrirUbicaciones)
            )
        )
    }
}

/** Lo que pide atención (solicitudes pendientes) se destaca con el color primario, además del número. */
@Composable
private fun FilaResumen(
    valor1: Int, texto1: Int, alTocar1: () -> Unit,
    valor2: Int, texto2: Int, alTocar2: () -> Unit,
    destacarPrimera: Boolean = false,
    destacarSegunda: Boolean = false
) {
    Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TarjetaResumen(
            valor = valor1.toString(),
            descripcion = stringResource(texto1),
            colorValor = if (destacarPrimera) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            alTocar = alTocar1,
            modifier = Modifier.weight(1f).fillMaxHeight()
        )
        TarjetaResumen(
            valor = valor2.toString(),
            descripcion = stringResource(texto2),
            colorValor = if (destacarSegunda) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            alTocar = alTocar2,
            modifier = Modifier.weight(1f).fillMaxHeight()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun InicioAdministradorPreview() {
    BYTOTheme {
        ContenidoInicioAdministrador(
            EstadoInicioAdministrador(cargando = false, administradorId = "AD-001", pendientes = 1, activas = 4),
            alAbrirUsuarios = {}, alAbrirUbicaciones = {}
        )
    }
}
