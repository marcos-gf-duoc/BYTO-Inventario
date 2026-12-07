package com.byto.ms.usuarios.repositorio;

import com.byto.ms.usuarios.modelo.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface SesionRepositorio extends JpaRepository<Sesion, String> {

    /** Cierra todas las sesiones de un usuario (al desactivarlo o cambiar su PIN). */
    @Transactional
    void deleteByUsuarioId(String usuarioId);
}
