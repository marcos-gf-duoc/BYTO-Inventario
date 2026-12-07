package com.byto.ms.inventario.repositorio;

import com.byto.ms.inventario.modelo.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductoRepositorio extends JpaRepository<Producto, String> {

    List<Producto> findAllByOrderByOrdenAsc();

    Optional<Producto> findByEan13(String ean13);
}
