package com.byto.ms.inventario.repositorio;

import com.byto.ms.inventario.modelo.Existencia;
import com.byto.ms.inventario.modelo.ExistenciaId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExistenciaRepositorio extends JpaRepository<Existencia, ExistenciaId> {

    List<Existencia> findByUbicacionId(String ubicacionId);
}
