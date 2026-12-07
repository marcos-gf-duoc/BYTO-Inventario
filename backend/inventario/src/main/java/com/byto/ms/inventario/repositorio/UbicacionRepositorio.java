package com.byto.ms.inventario.repositorio;

import com.byto.ms.inventario.modelo.Ubicacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UbicacionRepositorio extends JpaRepository<Ubicacion, String> {

    /** En el orden original (Casa Matriz, luego cada bodega seguida de sus tiendas). */
    List<Ubicacion> findAllByOrderByOrdenAsc();
}
