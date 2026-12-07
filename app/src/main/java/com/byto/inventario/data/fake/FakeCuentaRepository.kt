package com.byto.inventario.data.fake

import com.byto.inventario.data.model.CuentaUsuario
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.CodigosCuenta
import com.byto.inventario.data.repository.CuentaRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException

/**
 * [CuentaRepository] en memoria, para las pruebas unitarias: imita las respuestas del backend
 * sin red ni base de datos. Empieza vacío; cada prueba crea las cuentas que necesita con
 * [registrar] o [agregarCuenta]. Así no queda ninguna contraseña escrita en el código de la app.
 */
class FakeCuentaRepository : CuentaRepository {

    /** true = toda llamada lanza [SinConexionException], como si el servidor estuviera apagado. */
    var sinConexion = false

    /** Cuenta guardada junto a su contraseña (solo en memoria y solo en pruebas). */
    private data class CuentaGuardada(val cuenta: CuentaUsuario, val password: String)

    private val cuentas = mutableMapOf<String, CuentaGuardada>()
    private val codigosPendientes = mutableMapOf<String, String>()
    private var siguienteId = 1L

    /** Atajo para las pruebas: crea una cuenta con cualquier perfil (el registro solo crea Operadores). */
    fun agregarCuenta(nombre: String, correo: String, password: String, perfil: Perfil): CuentaUsuario {
        val cuenta = CuentaUsuario(siguienteId++, nombre, correo.trim().lowercase(), perfil)
        cuentas[cuenta.correo] = CuentaGuardada(cuenta, password)
        return cuenta
    }

    override suspend fun iniciarSesion(correo: String, password: String): CuentaUsuario {
        revisarConexion()
        val guardada = cuentas[correo.trim().lowercase()]
        // Igual que el backend: el mismo error si falla el correo o la contraseña.
        if (guardada == null || guardada.password != password) {
            throw ReglaNegocioException(CodigosCuenta.CREDENCIALES_INCORRECTAS, "Correo o contraseña incorrectos")
        }
        return guardada.cuenta
    }

    override suspend fun registrar(nombre: String, correo: String, password: String): CuentaUsuario {
        revisarConexion()
        if (cuentas.containsKey(correo.trim().lowercase())) {
            throw ReglaNegocioException(CodigosCuenta.CORREO_DUPLICADO, "El correo ya está registrado")
        }
        return agregarCuenta(nombre.trim(), correo, password, Perfil.OPERADOR)
    }

    override suspend fun solicitarCodigo(correo: String): String {
        revisarConexion()
        val clave = correo.trim().lowercase()
        if (!cuentas.containsKey(clave)) {
            throw ReglaNegocioException(CodigosCuenta.NO_ENCONTRADO, "No existe una cuenta con ese correo")
        }
        // Código fijo y conocido: las pruebas necesitan saber cuál es.
        codigosPendientes[clave] = CODIGO_PRUEBA
        return CODIGO_PRUEBA
    }

    override suspend fun confirmarRecuperacion(correo: String, codigo: String, nuevaPassword: String) {
        revisarConexion()
        val clave = correo.trim().lowercase()
        val guardada = cuentas[clave]
            ?: throw ReglaNegocioException(CodigosCuenta.NO_ENCONTRADO, "No existe una cuenta con ese correo")
        if (codigosPendientes[clave] != codigo.trim()) {
            throw ReglaNegocioException(CodigosCuenta.CODIGO_INVALIDO, "Código inválido o vencido")
        }
        cuentas[clave] = guardada.copy(password = nuevaPassword)
        // Un código sirve una sola vez.
        codigosPendientes.remove(clave)
    }

    override suspend fun actualizarPerfil(
        id: Long,
        nombre: String,
        passwordActual: String,
        nuevaPassword: String?
    ): CuentaUsuario {
        revisarConexion()
        val guardada = cuentas.values.find { it.cuenta.id == id }
            ?: throw ReglaNegocioException(CodigosCuenta.NO_ENCONTRADO, "El usuario no existe")
        if (guardada.password != passwordActual) {
            throw ReglaNegocioException(CodigosCuenta.CONTRASENA_ACTUAL_INCORRECTA, "La contraseña actual no es correcta")
        }
        val actualizada = guardada.copy(
            cuenta = guardada.cuenta.copy(nombre = nombre.trim()),
            password = nuevaPassword ?: guardada.password
        )
        cuentas[actualizada.cuenta.correo] = actualizada
        return actualizada.cuenta
    }

    private fun revisarConexion() {
        if (sinConexion) throw SinConexionException()
    }

    companion object {
        /** Código de recuperación que entrega siempre este repositorio falso. */
        const val CODIGO_PRUEBA = "123456"
    }
}
