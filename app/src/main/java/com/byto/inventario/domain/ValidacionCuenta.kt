package com.byto.inventario.domain

/** Motivos por los que un campo de los formularios de cuenta no es válido. */
enum class ErrorCuenta {
    NOMBRE_OBLIGATORIO,
    CORREO_OBLIGATORIO,
    CORREO_INVALIDO,

    /** El servidor ya tiene una cuenta con ese correo (registro). */
    CORREO_DUPLICADO,

    /** El servidor no tiene una cuenta con ese correo (recuperación). */
    CORREO_NO_REGISTRADO,
    PASSWORD_OBLIGATORIA,

    /** Menos de [ValidacionCuenta.LARGO_MINIMO_PASSWORD] caracteres. */
    PASSWORD_CORTA,

    /** Más de [ValidacionCuenta.LARGO_MAXIMO_PASSWORD] caracteres (límite de BCrypt en el backend). */
    PASSWORD_LARGA,
    CONFIRMACION_DISTINTA,
    CODIGO_OBLIGATORIO,

    /** No son 6 dígitos. */
    CODIGO_INCOMPLETO,

    /** El servidor dijo que el código no coincide o ya venció. */
    CODIGO_RECHAZADO,
    PASSWORD_ACTUAL_OBLIGATORIA,

    /** El servidor dijo que la contraseña actual no es la correcta. */
    PASSWORD_ACTUAL_INCORRECTA
}

/**
 * Errores de un formulario de cuenta, uno por campo (null = el campo está bien).
 * La usan los tres formularios (registro, recuperación y perfil); cada uno llena solo
 * los campos que tiene.
 */
data class ErroresCuenta(
    val nombre: ErrorCuenta? = null,
    val correo: ErrorCuenta? = null,
    val codigo: ErrorCuenta? = null,
    val passwordActual: ErrorCuenta? = null,
    val password: ErrorCuenta? = null,
    val confirmacion: ErrorCuenta? = null
) {
    val hayErrores: Boolean
        get() = listOf(nombre, correo, codigo, passwordActual, password, confirmacion).any { it != null }
}

/**
 * Reglas puras de los formularios de cuenta (sin Android, se prueban con JUnit).
 * Son las mismas que aplica el backend, para avisar antes de enviar; aun así el servidor
 * vuelve a revisarlas, porque nunca se confía solo en lo que valida el teléfono.
 */
object ValidacionCuenta {

    const val LARGO_MINIMO_PASSWORD = 6
    const val LARGO_MAXIMO_PASSWORD = 72
    const val LARGO_CODIGO = 6

    fun validarNombre(nombre: String): ErrorCuenta? =
        if (nombre.isBlank()) ErrorCuenta.NOMBRE_OBLIGATORIO else null

    fun validarCorreo(correo: String): ErrorCuenta? = when {
        correo.isBlank() -> ErrorCuenta.CORREO_OBLIGATORIO
        !ValidacionLogin.esCorreoValido(correo) -> ErrorCuenta.CORREO_INVALIDO
        else -> null
    }

    fun validarPassword(password: String): ErrorCuenta? = when {
        password.isEmpty() -> ErrorCuenta.PASSWORD_OBLIGATORIA
        password.length < LARGO_MINIMO_PASSWORD -> ErrorCuenta.PASSWORD_CORTA
        password.length > LARGO_MAXIMO_PASSWORD -> ErrorCuenta.PASSWORD_LARGA
        else -> null
    }

    /** La confirmación debe ser idéntica: evita guardar una contraseña con un error de tipeo. */
    fun validarConfirmacion(password: String, confirmacion: String): ErrorCuenta? =
        if (password != confirmacion) ErrorCuenta.CONFIRMACION_DISTINTA else null

    fun validarCodigo(codigo: String): ErrorCuenta? = when {
        codigo.isEmpty() -> ErrorCuenta.CODIGO_OBLIGATORIO
        codigo.length != LARGO_CODIGO || !codigo.all { it in '0'..'9' } -> ErrorCuenta.CODIGO_INCOMPLETO
        else -> null
    }

    /** Deja solo dígitos y como máximo 6, como el PIN del login anterior. */
    fun limpiarCodigo(texto: String): String = texto.filter { it in '0'..'9' }.take(LARGO_CODIGO)

    /** Registro: nombre, correo, contraseña y su confirmación. */
    fun validarRegistro(nombre: String, correo: String, password: String, confirmacion: String) =
        ErroresCuenta(
            nombre = validarNombre(nombre),
            correo = validarCorreo(correo),
            password = validarPassword(password),
            confirmacion = validarConfirmacion(password, confirmacion)
        )

    /** Recuperación, etapa 1: solo el correo. */
    fun validarSolicitud(correo: String) = ErroresCuenta(correo = validarCorreo(correo))

    /** Recuperación, etapa 2: código, nueva contraseña y su confirmación. */
    fun validarNuevaPassword(codigo: String, password: String, confirmacion: String) =
        ErroresCuenta(
            codigo = validarCodigo(codigo),
            password = validarPassword(password),
            confirmacion = validarConfirmacion(password, confirmacion)
        )

    /**
     * Perfil: el nombre y la contraseña actual son obligatorios. La nueva contraseña es
     * opcional: si se deja vacía (junto con su confirmación) solo se cambia el nombre.
     */
    fun validarPerfil(nombre: String, passwordActual: String, nueva: String, confirmacion: String) =
        ErroresCuenta(
            nombre = validarNombre(nombre),
            passwordActual = if (passwordActual.isEmpty()) ErrorCuenta.PASSWORD_ACTUAL_OBLIGATORIA else null,
            password = if (nueva.isEmpty()) null else validarPassword(nueva),
            confirmacion = validarConfirmacion(nueva, confirmacion)
        )

    /**
     * Traduce el código de rechazo del repositorio (CodigosCuenta) al campo que hay que corregir.
     * Devuelve null si el error no es de un campo (por ejemplo, un error del servidor).
     */
    fun desdeRechazo(codigo: String): ErroresCuenta? = when (codigo) {
        "CORREO_DUPLICADO" -> ErroresCuenta(correo = ErrorCuenta.CORREO_DUPLICADO)
        "NO_ENCONTRADO" -> ErroresCuenta(correo = ErrorCuenta.CORREO_NO_REGISTRADO)
        "CODIGO_INVALIDO" -> ErroresCuenta(codigo = ErrorCuenta.CODIGO_RECHAZADO)
        "CONTRASENA_ACTUAL_INCORRECTA" -> ErroresCuenta(passwordActual = ErrorCuenta.PASSWORD_ACTUAL_INCORRECTA)
        else -> null
    }
}
