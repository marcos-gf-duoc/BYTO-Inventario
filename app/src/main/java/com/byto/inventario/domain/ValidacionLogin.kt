package com.byto.inventario.domain

import java.util.Locale

/** Motivos por los que un campo del login (P01) no es válido. */
enum class ErrorLogin {
    CORREO_OBLIGATORIO,

    /** No tiene la forma nombre@dominio.algo. */
    CORREO_INVALIDO,
    PASSWORD_OBLIGATORIA,

    /** Tiene menos de [ValidacionLogin.LARGO_MINIMO_PASSWORD] caracteres. */
    PASSWORD_CORTA,

    /** El servidor rechazó el correo o la contraseña (no dice cuál, a propósito). */
    CREDENCIALES_INCORRECTAS
}

/** Error de cada campo; null = el campo está bien. */
data class ErroresLogin(
    val correo: ErrorLogin? = null,
    val password: ErrorLogin? = null
) {
    val hayErrores: Boolean get() = correo != null || password != null
}

/**
 * Validación pura del formulario de login (sin Android, se prueba con un test simple).
 *
 * Aquí solo se revisa el formato de lo escrito. Si la cuenta existe y la contraseña es la
 * suya lo decide el servidor: [desdeRechazo] traduce su respuesta al campo que hay que corregir.
 */
object ValidacionLogin {

    /** Mismo mínimo que exige el backend al registrar una cuenta. */
    const val LARGO_MINIMO_PASSWORD = 6

    /** Misma regla simple que usa el backend: algo@algo.algo, sin espacios. */
    private val FORMATO_CORREO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    /** " Nombre@Ejemplo.CL " → "nombre@ejemplo.cl". El backend guarda los correos en minúsculas. */
    fun normalizarCorreo(texto: String): String = texto.trim().lowercase(Locale.ROOT)

    fun esCorreoValido(correo: String): Boolean = FORMATO_CORREO.matches(correo.trim())

    /** Revisa cada campo por separado, para mostrar el error junto al que corresponde. */
    fun validar(correo: String, password: String): ErroresLogin = ErroresLogin(
        correo = when {
            correo.isBlank() -> ErrorLogin.CORREO_OBLIGATORIO
            !esCorreoValido(correo) -> ErrorLogin.CORREO_INVALIDO
            else -> null
        },
        password = when {
            password.isEmpty() -> ErrorLogin.PASSWORD_OBLIGATORIA
            password.length < LARGO_MINIMO_PASSWORD -> ErrorLogin.PASSWORD_CORTA
            else -> null
        }
    )

    /**
     * Convierte el código de rechazo del repositorio en el error del campo correspondiente.
     * Las credenciales incorrectas se muestran en la contraseña, que es lo que suele fallar.
     * Devuelve null si el código no es de un campo (por ejemplo, un error del servidor).
     */
    fun desdeRechazo(codigo: String): ErroresLogin? = when (codigo) {
        "CREDENCIALES_INCORRECTAS" -> ErroresLogin(password = ErrorLogin.CREDENCIALES_INCORRECTAS)
        else -> null
    }
}
