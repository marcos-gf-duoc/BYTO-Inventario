package com.byto.inventario.domain

import com.byto.inventario.data.model.Perfil

/**
 * Errores de los formularios de la propia cuenta: registro (P21), recuperación de PIN (P22),
 * perfil (P23) y cambio de PIN (P24). Los nombres coinciden con los códigos del backend
 * cuando existen (PIN_NO_COINCIDE, PIN_REPETIDO, PIN_DEBIL, PIN_INCORRECTO).
 */
enum class ErrorCampo {
    OBLIGATORIO,

    /** El perfil Administrador no se puede pedir por registro. */
    PERFIL_NO_PERMITIDO,
    ETIQUETA_CORTA,
    ETIQUETA_LARGA,

    /** Tiene menos de 6 dígitos. */
    PIN_INCOMPLETO,

    /** Dígitos iguales o seguidos (111111, 123456): fácil de adivinar. */
    PIN_DEBIL,
    PIN_NO_COINCIDE,

    /** El PIN nuevo es igual al actual. */
    PIN_REPETIDO,

    /** El backend dice que el PIN actual no es correcto. */
    PIN_INCORRECTO
}

/** Errores del registro, uno por campo; null = el campo está bien. */
data class ErroresRegistro(
    val perfil: ErrorCampo? = null,
    val etiqueta: ErrorCampo? = null,
    val pin: ErrorCampo? = null,
    val confirmacion: ErrorCampo? = null
) {
    val hayErrores: Boolean get() = listOfNotNull(perfil, etiqueta, pin, confirmacion).isNotEmpty()
}

/** Errores del cambio de PIN, uno por campo. */
data class ErroresCambioPin(
    val actual: ErrorCampo? = null,
    val nuevo: ErrorCampo? = null,
    val confirmacion: ErrorCampo? = null
) {
    val hayErrores: Boolean get() = listOfNotNull(actual, nuevo, confirmacion).isNotEmpty()
}

/**
 * Reglas puras de los formularios de cuenta (sin Android). Son las mismas que aplica el
 * microservicio de usuarios; aquí se revisan antes para mostrar el error junto a cada campo.
 */
object ValidacionFormulariosCuenta {

    const val ETIQUETA_MIN = 3
    const val ETIQUETA_MAX = 40

    /** Perfiles que se pueden pedir al registrarse (el Administrador no). */
    val perfilesRegistrables = listOf(Perfil.OPERADOR, Perfil.ENCARGADO_BODEGA, Perfil.GERENTE)

    /**
     * Un PIN débil es fácil de adivinar: todos los dígitos iguales (111111) o seguidos hacia
     * arriba o hacia abajo (123456, 654321). zipWithNext arma los pares de dígitos vecinos.
     */
    fun esPinDebil(pin: String): Boolean {
        val pares = pin.zipWithNext()
        return pares.all { (a, b) -> b == a } ||
            pares.all { (a, b) -> b == a + 1 } ||
            pares.all { (a, b) -> b == a - 1 }
    }

    /** Formato del PIN nuevo: obligatorio, 6 dígitos y no débil. */
    fun validarPinNuevo(pin: String): ErrorCampo? = when {
        pin.isEmpty() -> ErrorCampo.OBLIGATORIO
        pin.length != ValidacionLogin.LARGO_PIN -> ErrorCampo.PIN_INCOMPLETO
        esPinDebil(pin) -> ErrorCampo.PIN_DEBIL
        else -> null
    }

    fun validarConfirmacion(pin: String, confirmacion: String): ErrorCampo? = when {
        confirmacion.isEmpty() -> ErrorCampo.OBLIGATORIO
        confirmacion != pin -> ErrorCampo.PIN_NO_COINCIDE
        else -> null
    }

    /** Etiqueta visible (sin nombres reales): entre 3 y 40 caracteres, sin contar espacios de los bordes. */
    fun validarEtiqueta(etiqueta: String): ErrorCampo? {
        val limpia = etiqueta.trim()
        return when {
            limpia.isEmpty() -> ErrorCampo.OBLIGATORIO
            limpia.length < ETIQUETA_MIN -> ErrorCampo.ETIQUETA_CORTA
            limpia.length > ETIQUETA_MAX -> ErrorCampo.ETIQUETA_LARGA
            else -> null
        }
    }

    fun validarRegistro(perfil: Perfil?, etiqueta: String, pin: String, confirmacion: String) = ErroresRegistro(
        perfil = when (perfil) {
            null -> ErrorCampo.OBLIGATORIO
            !in perfilesRegistrables -> ErrorCampo.PERFIL_NO_PERMITIDO
            else -> null
        },
        etiqueta = validarEtiqueta(etiqueta),
        pin = validarPinNuevo(pin),
        confirmacion = validarConfirmacion(pin, confirmacion)
    )

    fun validarCambioPin(actual: String, nuevo: String, confirmacion: String) = ErroresCambioPin(
        actual = when {
            actual.isEmpty() -> ErrorCampo.OBLIGATORIO
            actual.length != ValidacionLogin.LARGO_PIN -> ErrorCampo.PIN_INCOMPLETO
            else -> null
        },
        nuevo = validarPinNuevo(nuevo) ?: if (nuevo == actual) ErrorCampo.PIN_REPETIDO else null,
        confirmacion = validarConfirmacion(nuevo, confirmacion)
    )

    /** Recuperación: solo se pide el ID. */
    fun validarRecuperacion(usuarioId: String): ErrorCampo? =
        if (usuarioId.isBlank()) ErrorCampo.OBLIGATORIO else null

    /**
     * Traduce el código de rechazo del backend al campo que hay que corregir, o null si no es
     * de un campo. [Pair.first] indica el campo: "pin", "confirmacion", "actual" o "perfil".
     */
    fun desdeRechazo(codigo: String): Pair<String, ErrorCampo>? = when (codigo) {
        "PIN_DEBIL" -> "pin" to ErrorCampo.PIN_DEBIL
        "PIN_NO_COINCIDE" -> "confirmacion" to ErrorCampo.PIN_NO_COINCIDE
        "PIN_REPETIDO" -> "pin" to ErrorCampo.PIN_REPETIDO
        "PIN_INCORRECTO" -> "actual" to ErrorCampo.PIN_INCORRECTO
        "PERFIL_NO_PERMITIDO" -> "perfil" to ErrorCampo.PERFIL_NO_PERMITIDO
        else -> null
    }
}
