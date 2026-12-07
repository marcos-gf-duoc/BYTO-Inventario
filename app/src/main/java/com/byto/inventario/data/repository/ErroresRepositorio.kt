package com.byto.inventario.data.repository

/** Qué conviene hacer ante un error. La interfaz decide cómo mostrarlo. */
enum class AccionSugerida {
    /** Problema pasajero (sin red, servidor apagado): mostrar P16 y permitir reintentar. */
    REINTENTAR,

    /** La sesión ya no sirve (token vencido o cerrado): volver a iniciar sesión. */
    VOLVER_AL_LOGIN,

    /** El servidor rechazó lo enviado: mostrar el error junto al dato que hay que corregir. */
    REVISAR_DATOS
}

/**
 * Base de todos los errores esperados de BYTO (POO: herencia y polimorfismo).
 *
 * - `sealed`: todas sus subclases directas están en este archivo, así el compilador conoce
 *   la lista completa (sirve, por ejemplo, para un `when` sin rama `else`).
 * - Polimorfismo: cada subclase responde [accion] a su manera. Quien atrapa un ErrorByto
 *   no necesita preguntar de qué tipo es: le pide la acción y actúa (ver InventarioConCopiaLocal).
 *
 * Jerarquía:
 * ```
 * ErrorByto
 * ├── SinConexionException                (REINTENTAR)
 * └── ReglaNegocioException               (REVISAR_DATOS)
 *     ├── SesionInvalidaException         (VOLVER_AL_LOGIN)
 *     └── SinPermisoException             (REVISAR_DATOS)
 * ```
 */
sealed class ErrorByto(mensaje: String) : Exception(mensaje) {
    abstract val accion: AccionSugerida
}

/**
 * No se pudo hablar con el servidor: sin red, backend apagado o tiempo agotado.
 * También la lanza el interruptor oculto "sin conexión" de la demo ([SimuladorConexion]).
 */
class SinConexionException : ErrorByto("Sin conexión con el servidor") {
    override val accion = AccionSugerida.REINTENTAR
}

/**
 * El servidor rechazó la petición por una regla de negocio o un dato inválido.
 * Imita el JSON de error de la API: { "codigo": "...", "mensaje": "..." }.
 *
 * `open`: se puede heredar. Los ViewModels que atrapan ReglaNegocioException atrapan
 * también a sus subclases, así que agregar una subclase no obliga a cambiarlos.
 *
 * La pantalla decide qué mostrar según [codigo] (con textos de strings.xml);
 * el mensaje sirve para depurar.
 */
open class ReglaNegocioException(
    val codigo: String,
    mensaje: String
) : ErrorByto(mensaje) {
    // open: las subclases pueden cambiar la acción (ver SesionInvalidaException).
    override open val accion = AccionSugerida.REVISAR_DATOS
}

/** 401: el token no existe, venció (12 horas) o se cerró. Hay que volver a ingresar. */
class SesionInvalidaException(codigo: String, mensaje: String) : ReglaNegocioException(codigo, mensaje) {
    override val accion = AccionSugerida.VOLVER_AL_LOGIN
}

/** 403: se sabe quién es, pero su perfil o sus ubicaciones no permiten la acción. */
class SinPermisoException(codigo: String, mensaje: String) : ReglaNegocioException(codigo, mensaje)
