package com.byto.inventario.data.remote

// Cuerpos JSON que viajan entre la app y el backend Spring Boot.
// Los nombres de los campos son EXACTAMENTE los de los records de Java del backend
// (backend/src/main/java/.../auth, producto y usuario): Gson los usa para armar y leer el JSON.
// Son clases "de transporte" (DTO): no salen de data/remote. El repositorio las convierte
// a los modelos de data/model, para que la UI no dependa del formato del servidor.

/** POST /api/auth/login */
data class LoginRequest(
    val correo: String,
    val password: String
)

/** POST /api/auth/registro */
data class RegistroRequest(
    val nombre: String,
    val correo: String,
    val password: String
)

/** POST /api/auth/recuperacion/solicitar */
data class SolicitarCodigoRequest(
    val correo: String
)

/**
 * Respuesta de la solicitud de código. El backend incluye el código solo porque es una
 * simulación: en un sistema real llegaría por correo y nunca en la respuesta.
 */
data class RespuestaCodigo(
    val mensaje: String,
    val codigo: String
)

/** POST /api/auth/recuperacion/confirmar */
data class ConfirmarRecuperacionRequest(
    val correo: String,
    val codigo: String,
    val nuevaPassword: String
)

/**
 * PUT /api/auth/perfil/{id}. La contraseña actual siempre es obligatoria;
 * la nueva es opcional (null = solo se cambia el nombre).
 */
data class PerfilRequest(
    val nombre: String,
    val passwordActual: String,
    val nuevaPassword: String?
)

/**
 * Usuario tal como lo devuelve el backend (UsuarioRespuesta.java). Nunca trae la contraseña.
 * @param rol texto del enum del backend: OPERADOR, ENCARGADO_BODEGA, GERENTE o ADMINISTRADOR.
 */
data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String
)

/**
 * Producto del catálogo del backend (Producto.java).
 * @param id lo asigna la base de datos: es null al crear un producto nuevo.
 */
data class ProductoDto(
    val id: Long?,
    val codigoInterno: String,
    val ean13: String,
    val nombre: String,
    val categoria: String
)

/** PUT /api/usuarios/{id}/rol */
data class CambioRolRequest(
    val rol: String
)
