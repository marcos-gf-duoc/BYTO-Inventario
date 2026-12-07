package com.byto.ms.usuarios.dto;

import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.modelo.Perfil;
import com.byto.ms.usuarios.modelo.Usuario;

import java.util.List;

/**
 * Lo que el backend responde sobre un usuario. A propósito NO incluye el hash del PIN:
 * la entidad nunca sale del servidor tal cual.
 */
public record UsuarioDto(
        String id,
        String etiqueta,
        Perfil perfil,
        EstadoUsuario estado,
        List<String> ubicacionesIds,
        List<String> ubicacionesConsultaIds,
        boolean debeCambiarPin,
        boolean solicitaRestablecimiento
) {
    public static UsuarioDto desde(Usuario u) {
        return new UsuarioDto(u.getId(), u.getEtiqueta(), u.getPerfil(), u.getEstado(),
                List.copyOf(u.getUbicacionesIds()), List.copyOf(u.getUbicacionesConsultaIds()),
                u.isDebeCambiarPin(), u.isSolicitaRestablecimiento());
    }
}
