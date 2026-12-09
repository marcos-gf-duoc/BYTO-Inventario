package com.byto.inventario.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.byto.inventario.BytoApp
import com.byto.inventario.ui.navigation.SesionViewModel
import com.byto.inventario.ui.screens.administrador.EditarCuentaViewModel
import com.byto.inventario.ui.screens.cuenta.CambiarPinViewModel
import com.byto.inventario.ui.screens.cuenta.PerfilViewModel
import com.byto.inventario.ui.screens.cuenta.RecuperarPinViewModel
import com.byto.inventario.ui.screens.cuenta.RegistroViewModel
import com.byto.inventario.ui.screens.administrador.GestionUsuariosViewModel
import com.byto.inventario.ui.screens.administrador.InicioAdministradorViewModel
import com.byto.inventario.ui.screens.alertas.AlertasViewModel
import com.byto.inventario.ui.screens.buscar.BuscarCodigoViewModel
import com.byto.inventario.ui.screens.detalle.DetalleProductoViewModel
import com.byto.inventario.ui.screens.escaner.EscanearCodigoViewModel
import com.byto.inventario.ui.screens.exportar.ExportarReporteViewModel
import com.byto.inventario.ui.screens.historial.HistorialViewModel
import com.byto.inventario.ui.screens.inicio.InicioEncargadoViewModel
import com.byto.inventario.ui.screens.inicio.InicioGerenteViewModel
import com.byto.inventario.ui.screens.inicio.InicioOperadorViewModel
import com.byto.inventario.ui.screens.inventario.InventarioViewModel
import com.byto.inventario.ui.screens.login.LoginViewModel
import com.byto.inventario.ui.screens.movimiento.ConfirmacionViewModel
import com.byto.inventario.ui.screens.movimiento.RegistrarMovimientoViewModel
import com.byto.inventario.ui.screens.reposicion.DeclararReposicionViewModel
import com.byto.inventario.ui.screens.seleccion.SeleccionUbicacionViewModel
import com.byto.inventario.ui.screens.sinconexion.SinConexionViewModel
import com.byto.inventario.ui.screens.ubicaciones.AdministrarUbicacionesViewModel

/**
 * Fábrica única de ViewModels. Android no sabe crear un ViewModel que pide parámetros
 * (un repositorio, por ejemplo), así que aquí se indica cómo crear cada uno,
 * sacando sus dependencias del [AppContainer].
 *
 * Uso en una pantalla: `viewModel(factory = FabricaViewModels.Factory)`.
 */
object FabricaViewModels {

    val Factory = viewModelFactory {
        initializer {
            val c = contenedor()
            SesionViewModel(c.sesionRepository, c.inventarioRepository, c.origenDatos)
        }
        initializer {
            val c = contenedor()
            LoginViewModel(c.inventarioRepository, c.sesionRepository, c.simuladorConexion)
        }
        initializer {
            val c = contenedor()
            SeleccionUbicacionViewModel(c.inventarioRepository, c.sesionRepository)
        }
        initializer { SinConexionViewModel(contenedor().simuladorConexion, contenedor().diagnosticoConexion) }
        initializer {
            val c = contenedor()
            InicioOperadorViewModel(c.inventarioRepository, c.sesionRepository)
        }
        initializer {
            val c = contenedor()
            InicioEncargadoViewModel(c.inventarioRepository, c.sesionRepository, c.feriadosRepository)
        }
        initializer {
            val c = contenedor()
            InicioGerenteViewModel(c.inventarioRepository, c.sesionRepository, c.feriadosRepository)
        }
        initializer {
            val c = contenedor()
            // createSavedStateHandle(): entrega los argumentos de la ruta (por ejemplo, el filtro).
            InventarioViewModel(c.inventarioRepository, c.sesionRepository, createSavedStateHandle())
        }
        initializer {
            val c = contenedor()
            DetalleProductoViewModel(c.inventarioRepository, c.sesionRepository, createSavedStateHandle())
        }
        initializer {
            val c = contenedor()
            BuscarCodigoViewModel(c.inventarioRepository, c.sesionRepository)
        }
        initializer { EscanearCodigoViewModel(contenedor().vibrador) }
        initializer {
            val c = contenedor()
            AlertasViewModel(c.inventarioRepository, c.sesionRepository)
        }
        initializer {
            val c = contenedor()
            DeclararReposicionViewModel(c.inventarioRepository, c.sesionRepository)
        }
        initializer {
            val c = contenedor()
            HistorialViewModel(c.inventarioRepository, c.sesionRepository)
        }
        initializer {
            val c = contenedor()
            AdministrarUbicacionesViewModel(c.inventarioRepository, c.sesionRepository)
        }
        initializer {
            val c = contenedor()
            ExportarReporteViewModel(c.inventarioRepository, c.sesionRepository, c.escritorArchivos)
        }
        initializer {
            val c = contenedor()
            RegistrarMovimientoViewModel(c.inventarioRepository, c.sesionRepository, createSavedStateHandle())
        }
        initializer {
            val c = contenedor()
            ConfirmacionViewModel(c.inventarioRepository, c.sesionRepository, createSavedStateHandle())
        }
        // ---------- Administrador (EFT) ----------
        initializer {
            val c = contenedor()
            InicioAdministradorViewModel(c.cuentasRepository, c.sesionRepository)
        }
        initializer {
            val c = contenedor()
            GestionUsuariosViewModel(c.cuentasRepository, c.sesionRepository, createSavedStateHandle())
        }
        initializer {
            val c = contenedor()
            EditarCuentaViewModel(c.cuentasRepository, c.inventarioRepository, c.sesionRepository, createSavedStateHandle())
        }
        // ---------- Cuenta propia (EFT) ----------
        initializer { RegistroViewModel(contenedor().cuentasRepository) }
        initializer { RecuperarPinViewModel(contenedor().cuentasRepository) }
        initializer {
            val c = contenedor()
            PerfilViewModel(c.cuentasRepository, c.sesionRepository)
        }
        initializer {
            val c = contenedor()
            CambiarPinViewModel(c.cuentasRepository, c.sesionRepository, createSavedStateHandle())
        }
    }

    /** Obtiene el AppContainer desde la Application que Android entrega al crear el ViewModel. */
    private fun CreationExtras.contenedor(): AppContainer =
        (this[APPLICATION_KEY] as BytoApp).container
}
