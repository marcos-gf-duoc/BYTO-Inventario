package com.byto.inventario.backend.producto;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la tabla de productos. Spring implementa estos métodos solo a partir de sus nombres,
 * sin que tengamos que escribir SQL.
 */
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigoInterno(String codigoInterno);

    Optional<Producto> findByEan13(String ean13);
}
