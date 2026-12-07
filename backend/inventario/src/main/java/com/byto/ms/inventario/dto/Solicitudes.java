package com.byto.ms.inventario.dto;

import com.byto.ms.inventario.modelo.Enums.EstadoAlerta;
import com.byto.ms.inventario.modelo.Enums.TipoMovimiento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cuerpos JSON que recibe el inventario. El operador NO viene en el cuerpo: se toma de la
 * sesión, así nadie puede registrar un movimiento a nombre de otro.
 */
public final class Solicitudes {

    private Solicitudes() {
    }

    /** Endpoint 7. En AJUSTE la cantidad trae signo (−2 = restar 2). */
    public record NuevoMovimiento(
            @NotNull TipoMovimiento tipo,
            @NotBlank String ubicacionId,
            @NotBlank String codigoInterno,
            @NotNull Integer cantidad,
            String motivo,
            @Size(max = 200) String observacion
    ) {
    }

    /** Endpoint 10. */
    public record NuevaReposicion(
            @NotBlank String ubicacionId,
            @NotBlank String codigoInterno,
            @Size(max = 200) String observacion
    ) {
    }

    /** Endpoint 3: { "activa": false }. */
    public record CambioEstadoUbicacion(@NotNull Boolean activa) {
    }

    /** Endpoint 11: { "estado": "REVISADA" }. */
    public record CambioEstadoAlerta(@NotNull EstadoAlerta estado) {
    }
}
