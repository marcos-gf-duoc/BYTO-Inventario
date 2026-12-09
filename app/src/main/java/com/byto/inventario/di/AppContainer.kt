package com.byto.inventario.di

import android.content.Context
import com.byto.inventario.data.local.BytoDatabase
import com.byto.inventario.data.local.LocalInventarioRepository
import com.byto.inventario.data.repository.InventarioRepository
import com.byto.inventario.data.repository.SesionRepository
import com.byto.inventario.BuildConfig
import com.byto.inventario.data.remote.ClientesHttp
import com.byto.inventario.data.remote.RemoteCuentasRepository
import com.byto.inventario.data.remote.RemoteFeriadosRepository
import com.byto.inventario.data.repository.FeriadosRepository
import com.byto.inventario.data.repository.CuentasRepository
import com.byto.inventario.data.remote.RemoteInventarioRepository
import com.byto.inventario.data.remote.TokenSesion
import com.byto.inventario.data.repository.DiagnosticoConexion
import com.byto.inventario.data.repository.InventarioConCopiaLocal
import com.byto.inventario.data.repository.RegistroFallasConexion
import com.byto.inventario.data.repository.OrigenDatos
import com.byto.inventario.data.repository.SimuladorConexion
import com.byto.inventario.dispositivo.EscritorArchivos
import com.byto.inventario.dispositivo.Vibrador

/**
 * Crea a mano las dependencias de la app, una sola vez (inyección manual, sin Hilt ni Koin).
 * Los ViewModels las reciben desde aquí en vez de crearlas ellos mismos.
 *
 * EFT: los datos vienen del backend (dos microservicios) por Retrofit, y Room guarda una copia
 * local para consultar sin conexión. Los ViewModels siguen recibiendo solo la interfaz
 * InventarioRepository: no saben de dónde salen los datos.
 *
 * @param context la Application; Room lo necesita para ubicar el archivo de la base,
 * y los recursos del teléfono (como el vibrador) para obtener sus servicios.
 */
class AppContainer(context: Context) {

    private val baseDatos = BytoDatabase.crear(context)

    /** Token de la sesión, solo en memoria. Lo comparten el repositorio remoto y el cliente HTTP. */
    private val tokenSesion = TokenSesion()

    /** Última falla de conexión con los microservicios (la anota el cliente HTTP, la muestra P16). */
    private val registroFallas = RegistroFallasConexion()

    private val clientes = ClientesHttp(
        tokenSesion, BuildConfig.URL_USUARIOS, BuildConfig.URL_INVENTARIO, BuildConfig.URL_FERIADOS, registroFallas
    )

    /** Almacenamiento externo: los microservicios. */
    private val repositorioRemoto = RemoteInventarioRepository(clientes.usuarios, clientes.inventario, tokenSesion)

    /** Almacenamiento local: copia de lo descargado, sin datos de demostración y sin retardo. */
    private val copiaLocal = LocalInventarioRepository(baseDatos, retardoMs = 0, cargarDatosIniciales = false)

    val sesionRepository = SesionRepository()

    /** Si el backend avisa que el token venció, se cierra la sesión y la app vuelve al login. */
    private val repositorio = InventarioConCopiaLocal(repositorioRemoto, copiaLocal) {
        sesionRepository.cerrarSesion()
    }

    /** Cuentas de usuario (Administrador): microservicio de usuarios, sin copia local. */
    val cuentasRepository: CuentasRepository = RemoteCuentasRepository(clientes.usuarios) {
        sesionRepository.cerrarSesion()
    }

    /** API externa de feriados, con respaldo en Room. Separada de los datos propios. */
    val feriadosRepository: FeriadosRepository = RemoteFeriadosRepository(clientes.feriados, baseDatos.feriadoDao())

    /** Lo que deben usar los ViewModels: la interfaz, no la implementación. */
    val inventarioRepository: InventarioRepository = repositorio

    /** El mismo repositorio, visto como interruptor oculto "sin conexión" (P01 y P16). */
    val simuladorConexion: SimuladorConexion = repositorio

    /** Solo lectura de la última falla de conexión, para P16. */
    val diagnosticoConexion: DiagnosticoConexion = registroFallas

    /** El mismo repositorio, visto como "¿estoy mostrando la copia local?". */
    val origenDatos: OrigenDatos = repositorio

    val vibrador = Vibrador(context)

    val escritorArchivos = EscritorArchivos(context)
}
