package com.byto.inventario.data.remote

import com.byto.inventario.data.model.CuentaUsuario
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.CodigosCuenta
import com.byto.inventario.data.repository.CuentaRepository
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException
import retrofit2.Response
import java.io.IOException

/**
 * [CuentaRepository] que habla con el backend Spring Boot mediante Retrofit.
 *
 * Su trabajo es traducir HTTP al idioma de la app:
 * - fallo de red (servidor apagado, sin internet) → [SinConexionException];
 * - respuesta 4xx/5xx → [ReglaNegocioException] con un código de [CodigosCuenta];
 * - respuesta correcta → modelo de data/model ([CuentaUsuario]).
 *
 * @param api recibe la interfaz y no la crea: así las pruebas pueden entregarle una falsa.
 */
class RemoteCuentaRepository(private val api: ApiBackend) : CuentaRepository {

    override suspend fun iniciarSesion(correo: String, password: String): CuentaUsuario {
        val respuesta = llamar { api.iniciarSesion(LoginRequest(correo, password)) }
        // En el login, 401 significa correo o contraseña incorrectos.
        return exigirCuerpo(respuesta, codigo401 = CodigosCuenta.CREDENCIALES_INCORRECTAS).aModelo()
    }

    override suspend fun registrar(nombre: String, correo: String, password: String): CuentaUsuario {
        val respuesta = llamar { api.registrar(RegistroRequest(nombre, correo, password)) }
        return exigirCuerpo(respuesta).aModelo()
    }

    override suspend fun solicitarCodigo(correo: String): String {
        val respuesta = llamar { api.solicitarCodigo(SolicitarCodigoRequest(correo)) }
        return exigirCuerpo(respuesta).codigo
    }

    override suspend fun confirmarRecuperacion(correo: String, codigo: String, nuevaPassword: String) {
        val respuesta = llamar {
            api.confirmarRecuperacion(ConfirmarRecuperacionRequest(correo, codigo, nuevaPassword))
        }
        // Aquí, 400 casi siempre es "Código inválido o vencido" (el formato ya lo validó la app).
        exigirExito(respuesta, codigo400 = CodigosCuenta.CODIGO_INVALIDO)
    }

    override suspend fun actualizarPerfil(
        id: Long,
        nombre: String,
        passwordActual: String,
        nuevaPassword: String?
    ): CuentaUsuario {
        val respuesta = llamar { api.actualizarPerfil(id, PerfilRequest(nombre, passwordActual, nuevaPassword)) }
        // En el perfil, 401 significa que la contraseña actual no coincide.
        return exigirCuerpo(respuesta, codigo401 = CodigosCuenta.CONTRASENA_ACTUAL_INCORRECTA).aModelo()
    }

    /**
     * Hace la petición y convierte un fallo de red en [SinConexionException].
     * Retrofit lanza IOException cuando no logra conectarse (servidor apagado, sin señal).
     */
    private suspend fun <T> llamar(peticion: suspend () -> Response<T>): Response<T> =
        try {
            peticion()
        } catch (e: IOException) {
            throw SinConexionException()
        }

    /** Si la respuesta fue correcta (2xx) devuelve su cuerpo; si no, lanza el error que corresponde. */
    private fun <T> exigirCuerpo(
        respuesta: Response<T>,
        codigo400: String = CodigosCuenta.DATOS_INVALIDOS,
        codigo401: String = CodigosCuenta.CREDENCIALES_INCORRECTAS
    ): T {
        exigirExito(respuesta, codigo400, codigo401)
        return respuesta.body()
            ?: throw ReglaNegocioException(CodigosCuenta.ERROR_SERVIDOR, "El servidor respondió sin datos")
    }

    /** Lanza [ReglaNegocioException] si el código HTTP no es 2xx. */
    private fun exigirExito(
        respuesta: Response<*>,
        codigo400: String = CodigosCuenta.DATOS_INVALIDOS,
        codigo401: String = CodigosCuenta.CREDENCIALES_INCORRECTAS
    ) {
        if (respuesta.isSuccessful) return
        val codigo = when (respuesta.code()) {
            400 -> codigo400
            401 -> codigo401
            404 -> CodigosCuenta.NO_ENCONTRADO
            409 -> CodigosCuenta.CORREO_DUPLICADO
            else -> CodigosCuenta.ERROR_SERVIDOR
        }
        // El backend explica el error en texto plano; se guarda como mensaje para depurar.
        val mensaje = respuesta.errorBody()?.string().orEmpty()
        throw ReglaNegocioException(codigo, "HTTP ${respuesta.code()}: $mensaje")
    }
}

/**
 * Convierte el usuario del backend en el modelo de la app.
 * El rol llega como texto; si la app no lo conoce, se rechaza en vez de adivinar permisos.
 */
fun UsuarioDto.aModelo(): CuentaUsuario {
    val perfil = Perfil.entries.find { it.name == rol }
        ?: throw ReglaNegocioException(CodigosCuenta.ROL_DESCONOCIDO, "Rol desconocido: $rol")
    return CuentaUsuario(id = id, nombre = nombre, correo = correo, perfil = perfil)
}
