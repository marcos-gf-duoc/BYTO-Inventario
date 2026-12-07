package com.byto.inventario.data.remote

import com.byto.inventario.data.model.EstadoAlerta
import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.model.TipoAlerta
import com.byto.inventario.data.model.TipoMovimiento
import com.byto.inventario.data.model.TipoUbicacion

// DTO (Data Transfer Object): la forma exacta del JSON que envía o recibe el backend.
// Gson los llena por reflexión, por eso:
// - Los campos que el servidor puede mandar en null se declaran con "?".
// - Las fechas llegan como texto ISO ("2026-10-16T13:10:00Z") y se convierten a Instant en MapeosRemotos.
// Los DTO no salen de data/remote: el repositorio los convierte a los modelos de data/model.

// ---------- Microservicio de usuarios ----------

data class SolicitudLoginDto(val usuarioId: String, val pin: String) {
    // toString propio: si algún registro imprime el objeto, el PIN no aparece.
    override fun toString() = "SolicitudLoginDto(usuarioId=$usuarioId)"
}

data class UsuarioDto(
    val id: String,
    val etiqueta: String,
    val perfil: Perfil?,
    val estado: String?,
    val ubicacionesIds: List<String>?,
    val ubicacionesConsultaIds: List<String>?,
    val debeCambiarPin: Boolean?,
    val solicitaRestablecimiento: Boolean?
)

data class LoginDto(val token: String, val usuario: UsuarioDto)

/** Cuerpo del registro. toString oculta los PIN por si el objeto se registra en un log. */
data class RegistroDto(val perfil: Perfil, val etiqueta: String, val pin: String, val pinConfirmacion: String) {
    override fun toString() = "RegistroDto(perfil=$perfil, etiqueta=$etiqueta)"
}

data class RecuperacionDto(val usuarioId: String)

data class EditarPerfilDto(val etiqueta: String)

data class CambioPinDto(val pinActual: String, val pinNuevo: String, val pinConfirmacion: String) {
    override fun toString() = "CambioPinDto(***)"
}

/** Cuerpo del PUT /usuarios/{id} (Administrador). */
data class ActualizarCuentaDto(
    val estado: String,
    val ubicacionesIds: List<String>,
    val ubicacionesConsultaIds: List<String>
)

/** El PIN temporal se muestra una sola vez; toString lo oculta por si se registra el objeto. */
data class PinTemporalDto(val usuarioId: String, val pinTemporal: String) {
    override fun toString() = "PinTemporalDto(usuarioId=$usuarioId)"
}

// ---------- Microservicio de inventario ----------

data class UbicacionDto(
    val id: String,
    val nombre: String,
    val tipo: TipoUbicacion?,
    val dependeDeId: String?,
    val activa: Boolean
)

data class ProductoDto(val ean13: String, val codigoInterno: String, val nombre: String, val categoria: String)

data class ExistenciaDto(val ubicacionId: String, val codigoInterno: String, val stock: Int, val stockMinimo: Int)

data class ExistenciaDetalleDto(val existencia: ExistenciaDto, val producto: ProductoDto, val estado: EstadoStock?)

data class MovimientoDto(
    val id: String,
    val tipo: TipoMovimiento?,
    val ubicacionId: String,
    val codigoInterno: String,
    val cantidad: Int,
    val stockAntes: Int,
    val stockDespues: Int,
    val fechaUtc: String,
    val operadorId: String,
    val motivo: String?,
    val observacion: String?
)

data class AlertaDto(
    val id: String,
    val tipo: TipoAlerta?,
    val ubicacionId: String,
    val codigoInterno: String,
    val estado: EstadoAlerta?,
    val fechaUtc: String,
    val nivel: EstadoStock?,
    val diferencia: Int?,
    val movimientoId: String?,
    val declaradaPorId: String?,
    val observacion: String?
)

data class ResultadoMovimientoDto(val movimiento: MovimientoDto, val alertasGeneradas: List<AlertaDto>?)

data class ResumenUbicacionDto(
    val ubicacion: UbicacionDto,
    val totalUnidades: Int,
    val productosNormal: Int,
    val productosBajo: Int,
    val productosCritico: Int,
    val productosSinStock: Int,
    val alertasAbiertas: Int
)

data class TableroDto(val resumenes: List<ResumenUbicacionDto>, val totalAlertasAbiertas: Int)

/** Cuerpo del POST /movimientos. Sin operador: el servidor lo toma de la sesión. */
data class NuevoMovimientoDto(
    val tipo: TipoMovimiento,
    val ubicacionId: String,
    val codigoInterno: String,
    val cantidad: Int,
    val motivo: String?,
    val observacion: String?
)

data class NuevaReposicionDto(val ubicacionId: String, val codigoInterno: String, val observacion: String?)

data class CambioEstadoUbicacionDto(val activa: Boolean)

data class CambioEstadoAlertaDto(val estado: EstadoAlerta)

// ---------- Errores ----------

/** Cuerpo de todo error del backend: { "codigo": "...", "mensaje": "..." }. */
data class ErrorDto(val codigo: String?, val mensaje: String?)
