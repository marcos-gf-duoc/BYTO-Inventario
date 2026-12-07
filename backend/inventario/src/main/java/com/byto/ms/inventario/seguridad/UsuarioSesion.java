package com.byto.ms.inventario.seguridad;

import com.byto.ms.inventario.modelo.Enums.Perfil;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Quién hace la petición, según el microservicio de usuarios (GET /api/v1/sesion).
 * ignoreUnknown: se leen solo los campos que este servicio necesita.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UsuarioSesion(
        String id,
        Perfil perfil,
        List<String> ubicacionesIds,
        List<String> ubicacionesConsultaIds
) {
    public UsuarioSesion {
        ubicacionesIds = ubicacionesIds == null ? List.of() : List.copyOf(ubicacionesIds);
        ubicacionesConsultaIds = ubicacionesConsultaIds == null ? List.of() : List.copyOf(ubicacionesConsultaIds);
    }
}
