package com.byto.ms.inventario.dto;

import com.byto.ms.inventario.modelo.Alerta;
import com.byto.ms.inventario.modelo.Enums.EstadoStock;
import com.byto.ms.inventario.modelo.Existencia;
import com.byto.ms.inventario.modelo.Movimiento;
import com.byto.ms.inventario.modelo.Producto;
import com.byto.ms.inventario.modelo.Ubicacion;

import java.util.List;

/**
 * Respuestas JSON con la misma forma que los modelos de la app (data/model), para que
 * Retrofit las convierta directamente.
 */
public final class Respuestas {

    private Respuestas() {
    }

    public record ExistenciaDto(String ubicacionId, String codigoInterno, int stock, int stockMinimo) {
        public static ExistenciaDto desde(Existencia e) {
            return new ExistenciaDto(e.getUbicacionId(), e.getCodigoInterno(), e.getStock(), e.getStockMinimo());
        }
    }

    /** Endpoints 4 y 5: la existencia con su producto y el estado calculado (Normal, Bajo...). */
    public record ExistenciaDetalle(ExistenciaDto existencia, Producto producto, EstadoStock estado) {
    }

    /** Endpoint 7: el movimiento guardado y las alertas que abrió. */
    public record ResultadoMovimiento(Movimiento movimiento, List<Alerta> alertasGeneradas) {
    }

    public record ResumenUbicacion(Ubicacion ubicacion, int totalUnidades, int productosNormal, int productosBajo,
                                   int productosCritico, int productosSinStock, int alertasAbiertas) {
    }

    /** Endpoint 12: resumen global para el Gerente. */
    public record Tablero(List<ResumenUbicacion> resumenes, int totalAlertasAbiertas) {
    }
}
