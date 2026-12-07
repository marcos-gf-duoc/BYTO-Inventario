package com.byto.inventario.ui

import com.byto.inventario.data.fake.DatosSinteticos
import com.byto.inventario.data.repository.SesionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Regla de JUnit para probar ViewModels (guía 1 del curso): reemplaza el hilo principal de
 * Android (que no existe en la JVM) por un despachador de prueba que ejecuta de inmediato
 * las corrutinas de viewModelScope. Uso: `@get:Rule val corrutinas = ReglaCorrutinas()`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReglaCorrutinas : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/**
 * Sesión con un usuario de demostración y, opcionalmente, su ubicación activa.
 * Ejemplo: `sesionDe("OP-001", "T-ST-1")`.
 */
fun sesionDe(usuarioId: String, ubicacionId: String? = null): SesionRepository = SesionRepository().apply {
    iniciarSesion(DatosSinteticos.usuarios.first { it.id == usuarioId })
    ubicacionId?.let { id -> seleccionarUbicacion(DatosSinteticos.ubicaciones.first { it.id == id }) }
}
