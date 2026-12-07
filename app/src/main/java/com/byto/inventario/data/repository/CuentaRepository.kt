package com.byto.inventario.data.repository

import com.byto.inventario.data.model.CuentaUsuario

/**
 * Cuentas de usuario: inicio de sesión, registro, recuperación de contraseña y perfil.
 *
 * Es una interfaz para que los ViewModels no sepan de dónde vienen los datos. La cumplen:
 * - RemoteCuentaRepository: habla con el backend Spring Boot (la app real).
 * - FakeCuentaRepository: guarda las cuentas en memoria (pruebas unitarias).
 * Cada una implementa las mismas funciones a su manera: eso es polimorfismo.
 *
 * Errores que puede lanzar cualquier función:
 * - [SinConexionException]: no se pudo hablar con el servidor.
 * - [ReglaNegocioException]: el servidor rechazó la petición; su código es uno de [CodigosCuenta].
 */
interface CuentaRepository {

    /** Devuelve la cuenta si el correo y la contraseña son correctos. */
    suspend fun iniciarSesion(correo: String, password: String): CuentaUsuario

    /** Crea una cuenta nueva. El servidor siempre le asigna el perfil Operador. */
    suspend fun registrar(nombre: String, correo: String, password: String): CuentaUsuario

    /**
     * Pide un código de recuperación de 6 dígitos y lo devuelve.
     * SIMULACIÓN: en un sistema real el código llegaría por correo, no a la app.
     */
    suspend fun solicitarCodigo(correo: String): String

    /** Cambia la contraseña si el código es válido y no ha vencido. */
    suspend fun confirmarRecuperacion(correo: String, codigo: String, nuevaPassword: String)

    /**
     * Cambia el nombre y, si [nuevaPassword] no es null, también la contraseña.
     * Siempre exige la contraseña actual.
     */
    suspend fun actualizarPerfil(
        id: Long,
        nombre: String,
        passwordActual: String,
        nuevaPassword: String?
    ): CuentaUsuario
}

/** Códigos de [ReglaNegocioException] que usan los repositorios de cuentas. */
object CodigosCuenta {
    /** 401 en el login: correo o contraseña incorrectos (no se dice cuál, a propósito). */
    const val CREDENCIALES_INCORRECTAS = "CREDENCIALES_INCORRECTAS"

    /** 401 en el perfil: la contraseña actual no coincide. */
    const val CONTRASENA_ACTUAL_INCORRECTA = "CONTRASENA_ACTUAL_INCORRECTA"

    /** 409 en el registro. */
    const val CORREO_DUPLICADO = "CORREO_DUPLICADO"

    /** 404: no existe una cuenta con ese correo o ID. */
    const val NO_ENCONTRADO = "NO_ENCONTRADO"

    /** 400 en la recuperación: el código no coincide o ya venció. */
    const val CODIGO_INVALIDO = "CODIGO_INVALIDO"

    /** 400 en general: el servidor rechazó el formato de algún dato. */
    const val DATOS_INVALIDOS = "DATOS_INVALIDOS"

    /** El servidor respondió con un rol que la app no conoce. */
    const val ROL_DESCONOCIDO = "ROL_DESCONOCIDO"

    /** Cualquier otra respuesta inesperada (por ejemplo, 500). */
    const val ERROR_SERVIDOR = "ERROR_SERVIDOR"
}
