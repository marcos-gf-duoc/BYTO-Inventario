package com.byto.ms.usuarios.repositorio;

import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.modelo.Perfil;
import com.byto.ms.usuarios.modelo.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a la tabla "usuarios". JpaRepository ya trae guardar, buscar por ID, listar y borrar;
 * Spring Data crea el SQL de los métodos de abajo a partir de su nombre.
 */
public interface UsuarioRepositorio extends JpaRepository<Usuario, String> {

    List<Usuario> findByEstadoOrderByIdAsc(EstadoUsuario estado);

    List<Usuario> findBySolicitaRestablecimientoTrueOrderByIdAsc();

    List<Usuario> findByPerfilAndEstadoOrderByIdAsc(Perfil perfil, EstadoUsuario estado);

    /** Todos los IDs que empiezan con un prefijo ("OP-"), para numerar el siguiente. */
    List<Usuario> findByIdStartingWith(String prefijo);
}
