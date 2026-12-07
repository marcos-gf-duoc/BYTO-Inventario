package com.byto.inventario.data.remote

import com.byto.inventario.data.model.Alerta
import com.byto.inventario.data.model.Cuenta
import com.byto.inventario.data.model.EstadoCuenta
import com.byto.inventario.data.model.EstadoAlerta
import com.byto.inventario.data.model.Existencia
import com.byto.inventario.data.model.ExistenciaDetalle
import com.byto.inventario.data.model.Movimiento
import com.byto.inventario.data.model.Producto
import com.byto.inventario.data.model.ResultadoMovimiento
import com.byto.inventario.data.model.ResumenUbicacion
import com.byto.inventario.data.model.Tablero
import com.byto.inventario.data.model.Ubicacion
import com.byto.inventario.data.model.Usuario
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.domain.ReglasInventario
import java.time.Instant

// Conversión de los DTO (JSON) a los modelos de la app. Si el servidor manda algo que la app
// no entiende (un enum desconocido, por ejemplo), se lanza RESPUESTA_INVALIDA en vez de
// dejar pasar un dato roto a la pantalla.

private fun invalida(campo: String): Nothing =
    throw ReglaNegocioException("RESPUESTA_INVALIDA", "El servidor envió un valor no reconocido en $campo.")

fun UsuarioDto.aModelo() = Usuario(
    id = id,
    etiqueta = etiqueta,
    perfil = perfil ?: invalida("perfil"),
    ubicacionesIds = ubicacionesIds.orEmpty(),
    ubicacionesConsultaIds = ubicacionesConsultaIds.orEmpty(),
    debeCambiarPin = debeCambiarPin == true
)

fun UsuarioDto.aCuenta() = Cuenta(
    id = id,
    etiqueta = etiqueta,
    perfil = perfil ?: invalida("perfil"),
    estado = estado?.let { texto -> EstadoCuenta.entries.find { it.name == texto } } ?: invalida("estado de la cuenta"),
    ubicacionesIds = ubicacionesIds.orEmpty(),
    ubicacionesConsultaIds = ubicacionesConsultaIds.orEmpty(),
    debeCambiarPin = debeCambiarPin == true,
    solicitaRestablecimiento = solicitaRestablecimiento == true
)

fun UbicacionDto.aModelo() = Ubicacion(id, nombre, tipo ?: invalida("tipo de ubicación"), dependeDeId, activa)

fun ProductoDto.aModelo() = Producto(ean13, codigoInterno, nombre, categoria)

fun ExistenciaDto.aModelo() = Existencia(ubicacionId, codigoInterno, stock, stockMinimo)

/** Si el servidor no manda el estado, se calcula con la misma regla del dominio. */
fun ExistenciaDetalleDto.aModelo() = ExistenciaDetalle(
    existencia.aModelo(), producto.aModelo(), estado ?: ReglasInventario.estadoDe(existencia.stock)
)

fun MovimientoDto.aModelo() = Movimiento(
    id, tipo ?: invalida("tipo de movimiento"), ubicacionId, codigoInterno, cantidad, stockAntes, stockDespues,
    Instant.parse(fechaUtc), operadorId, motivo, observacion
)

fun AlertaDto.aModelo() = Alerta(
    id, tipo ?: invalida("tipo de alerta"), ubicacionId, codigoInterno, estado ?: EstadoAlerta.ABIERTA,
    Instant.parse(fechaUtc), nivel, diferencia, movimientoId, declaradaPorId, observacion
)

fun ResultadoMovimientoDto.aModelo() =
    ResultadoMovimiento(movimiento.aModelo(), alertasGeneradas.orEmpty().map { it.aModelo() })

fun TableroDto.aModelo() = Tablero(
    resumenes.map {
        ResumenUbicacion(
            it.ubicacion.aModelo(), it.totalUnidades, it.productosNormal, it.productosBajo,
            it.productosCritico, it.productosSinStock, it.alertasAbiertas
        )
    },
    totalAlertasAbiertas
)
