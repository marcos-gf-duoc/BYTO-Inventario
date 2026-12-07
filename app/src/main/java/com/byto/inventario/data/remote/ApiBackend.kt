package com.byto.inventario.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Endpoints del backend propio (Spring Boot). Retrofit genera el código que hace cada
 * petición HTTP a partir de estas anotaciones: aquí solo se declara QUÉ se pide.
 *
 * Todas devuelven Response<...> (y no el objeto directo) para poder leer el código HTTP:
 * así el repositorio distingue, por ejemplo, 401 (credenciales malas) de 409 (correo repetido).
 *
 * Los endpoints que responden texto plano (como "Contraseña actualizada") usan ResponseBody,
 * porque Gson fallaría al intentar leer ese texto como JSON.
 */
interface ApiBackend {

    // ---------- Cuentas: /api/auth ----------

    @POST("api/auth/login")
    suspend fun iniciarSesion(@Body datos: LoginRequest): Response<UsuarioDto>

    @POST("api/auth/registro")
    suspend fun registrar(@Body datos: RegistroRequest): Response<UsuarioDto>

    @POST("api/auth/recuperacion/solicitar")
    suspend fun solicitarCodigo(@Body datos: SolicitarCodigoRequest): Response<RespuestaCodigo>

    @POST("api/auth/recuperacion/confirmar")
    suspend fun confirmarRecuperacion(@Body datos: ConfirmarRecuperacionRequest): Response<ResponseBody>

    @PUT("api/auth/perfil/{id}")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body datos: PerfilRequest): Response<UsuarioDto>

    // ---------- Catálogo de productos: /api/productos (CRUD) ----------

    @GET("api/productos")
    suspend fun listarProductos(): Response<List<ProductoDto>>

    @GET("api/productos/{id}")
    suspend fun obtenerProducto(@Path("id") id: Long): Response<ProductoDto>

    @POST("api/productos")
    suspend fun crearProducto(@Body datos: ProductoDto): Response<ProductoDto>

    @PUT("api/productos/{id}")
    suspend fun actualizarProducto(@Path("id") id: Long, @Body datos: ProductoDto): Response<ProductoDto>

    @DELETE("api/productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: Long): Response<Unit>

    // ---------- Gestión de usuarios (solo Administrador): /api/usuarios ----------
    // El backend verifica en cada petición que las cabeceras sean de un administrador.

    @GET("api/usuarios")
    suspend fun listarUsuarios(
        @Header("X-Admin-Correo") correoAdmin: String,
        @Header("X-Admin-Password") passwordAdmin: String
    ): Response<List<UsuarioDto>>

    @PUT("api/usuarios/{id}/rol")
    suspend fun cambiarRol(
        @Path("id") id: Long,
        @Body datos: CambioRolRequest,
        @Header("X-Admin-Correo") correoAdmin: String,
        @Header("X-Admin-Password") passwordAdmin: String
    ): Response<UsuarioDto>
}
