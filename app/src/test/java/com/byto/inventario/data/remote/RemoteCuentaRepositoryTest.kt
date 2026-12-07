package com.byto.inventario.data.remote

import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.CodigosCuenta
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas de la traducción HTTP → app de [RemoteCuentaRepository], sin servidor:
 * se le entrega una [ApiBackend] falsa que responde lo que cada prueba necesita.
 * Funciona porque el repositorio recibe la interfaz en el constructor (no la crea él).
 */
class RemoteCuentaRepositoryTest {

    private val usuario = UsuarioDto(id = 7, nombre = "Cuenta de prueba", correo = "prueba@ejemplo.cl", rol = "GERENTE")

    /** Respuesta de error como la del backend: código HTTP y un texto plano. */
    private fun <T> error(codigo: Int): Response<T> =
        Response.error(codigo, "detalle".toResponseBody("text/plain".toMediaType()))

    /** Espera que [bloque] lance ReglaNegocioException con [codigoEsperado]. */
    private suspend fun esperarRechazo(codigoEsperado: String, bloque: suspend () -> Unit) {
        try {
            bloque()
            fail("Se esperaba ReglaNegocioException($codigoEsperado)")
        } catch (e: ReglaNegocioException) {
            assertEquals(codigoEsperado, e.codigo)
        }
    }

    @Test
    fun loginCorrectoDevuelveLaCuentaConSuPerfil() = runTest {
        val repo = RemoteCuentaRepository(ApiFalsa(login = Response.success(usuario)))
        val cuenta = repo.iniciarSesion("prueba@ejemplo.cl", "secreto1")
        assertEquals(7L, cuenta.id)
        assertEquals(Perfil.GERENTE, cuenta.perfil)
    }

    @Test
    fun login401SonCredencialesIncorrectas() = runTest {
        val repo = RemoteCuentaRepository(ApiFalsa(login = error(401)))
        esperarRechazo(CodigosCuenta.CREDENCIALES_INCORRECTAS) { repo.iniciarSesion("a@b.cl", "x") }
    }

    @Test
    fun fallaDeRedEsSinConexion() = runTest {
        val repo = RemoteCuentaRepository(ApiFalsa(sinRed = true))
        try {
            repo.iniciarSesion("a@b.cl", "secreto1")
            fail("Se esperaba SinConexionException")
        } catch (e: SinConexionException) {
            // Correcto: el ViewModel llevará a P16.
        }
    }

    @Test
    fun rolDesconocidoSeRechaza() = runTest {
        val raro = usuario.copy(rol = "SUPERUSUARIO")
        val repo = RemoteCuentaRepository(ApiFalsa(login = Response.success(raro)))
        esperarRechazo(CodigosCuenta.ROL_DESCONOCIDO) { repo.iniciarSesion("a@b.cl", "secreto1") }
    }

    @Test
    fun registro409EsCorreoDuplicado() = runTest {
        val repo = RemoteCuentaRepository(ApiFalsa(registro = error(409)))
        esperarRechazo(CodigosCuenta.CORREO_DUPLICADO) { repo.registrar("N", "a@b.cl", "secreto1") }
    }

    @Test
    fun solicitarCodigoDevuelveElCodigoYel404EsNoEncontrado() = runTest {
        val bien = RemoteCuentaRepository(ApiFalsa(solicitar = Response.success(RespuestaCodigo("ok", "654321"))))
        assertEquals("654321", bien.solicitarCodigo("a@b.cl"))

        val mal = RemoteCuentaRepository(ApiFalsa(solicitar = error(404)))
        esperarRechazo(CodigosCuenta.NO_ENCONTRADO) { mal.solicitarCodigo("a@b.cl") }
    }

    @Test
    fun confirmar400EsCodigoInvalido() = runTest {
        val repo = RemoteCuentaRepository(ApiFalsa(confirmar = error(400)))
        esperarRechazo(CodigosCuenta.CODIGO_INVALIDO) { repo.confirmarRecuperacion("a@b.cl", "000000", "secreto1") }
    }

    @Test
    fun confirmarCorrectoNoLanzaNada() = runTest {
        val ok = Response.success("Contraseña actualizada".toResponseBody("text/plain".toMediaType()))
        RemoteCuentaRepository(ApiFalsa(confirmar = ok)).confirmarRecuperacion("a@b.cl", "123456", "secreto1")
    }

    @Test
    fun perfil401EsContrasenaActualIncorrectaYel500EsErrorDelServidor() = runTest {
        val repo401 = RemoteCuentaRepository(ApiFalsa(perfil = error(401)))
        esperarRechazo(CodigosCuenta.CONTRASENA_ACTUAL_INCORRECTA) { repo401.actualizarPerfil(7, "N", "x", null) }

        val repo500 = RemoteCuentaRepository(ApiFalsa(perfil = error(500)))
        esperarRechazo(CodigosCuenta.ERROR_SERVIDOR) { repo500.actualizarPerfil(7, "N", "x", null) }
    }

    @Test
    fun perfilCorrectoDevuelveLaCuentaActualizada() = runTest {
        val repo = RemoteCuentaRepository(ApiFalsa(perfil = Response.success(usuario.copy(nombre = "Nuevo"))))
        assertEquals("Nuevo", repo.actualizarPerfil(7, "Nuevo", "secreto1", null).nombre)
    }

    /**
     * [ApiBackend] falsa: cada endpoint de cuentas devuelve la respuesta indicada.
     * Los de productos y usuarios no se usan en estas pruebas.
     */
    private class ApiFalsa(
        private val login: Response<UsuarioDto>? = null,
        private val registro: Response<UsuarioDto>? = null,
        private val solicitar: Response<RespuestaCodigo>? = null,
        private val confirmar: Response<ResponseBody>? = null,
        private val perfil: Response<UsuarioDto>? = null,
        private val sinRed: Boolean = false
    ) : ApiBackend {
        private fun <T> responder(r: Response<T>?): Response<T> {
            if (sinRed) throw IOException("Sin red")
            return r ?: throw UnsupportedOperationException()
        }

        override suspend fun iniciarSesion(datos: LoginRequest) = responder(login)
        override suspend fun registrar(datos: RegistroRequest) = responder(registro)
        override suspend fun solicitarCodigo(datos: SolicitarCodigoRequest) = responder(solicitar)
        override suspend fun confirmarRecuperacion(datos: ConfirmarRecuperacionRequest) = responder(confirmar)
        override suspend fun actualizarPerfil(id: Long, datos: PerfilRequest) = responder(perfil)

        override suspend fun listarProductos(): Response<List<ProductoDto>> = throw UnsupportedOperationException()
        override suspend fun obtenerProducto(id: Long): Response<ProductoDto> = throw UnsupportedOperationException()
        override suspend fun crearProducto(datos: ProductoDto): Response<ProductoDto> = throw UnsupportedOperationException()
        override suspend fun actualizarProducto(id: Long, datos: ProductoDto): Response<ProductoDto> =
            throw UnsupportedOperationException()
        override suspend fun eliminarProducto(id: Long): Response<Unit> = throw UnsupportedOperationException()
        override suspend fun listarUsuarios(correoAdmin: String, passwordAdmin: String): Response<List<UsuarioDto>> =
            throw UnsupportedOperationException()
        override suspend fun cambiarRol(
            id: Long, datos: CambioRolRequest, correoAdmin: String, passwordAdmin: String
        ): Response<UsuarioDto> = throw UnsupportedOperationException()
    }
}
