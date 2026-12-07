package com.byto.ms.inventario.repositorio;

import com.byto.ms.inventario.modelo.Alerta;
import com.byto.ms.inventario.modelo.Enums.EstadoAlerta;
import com.byto.ms.inventario.modelo.Enums.TipoAlerta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AlertaRepositorio extends JpaRepository<Alerta, String> {

    /** Alertas filtradas (endpoint 9): un filtro en null significa "todas". */
    @Query("""
            select a from Alerta a
            where (:ubicacionId is null or a.ubicacionId = :ubicacionId)
              and (:tipo is null or a.tipo = :tipo)
              and (:estado is null or a.estado = :estado)
            order by a.fechaUtc desc, a.id asc
            """)
    List<Alerta> filtrar(@Param("ubicacionId") String ubicacionId,
                         @Param("tipo") TipoAlerta tipo,
                         @Param("estado") EstadoAlerta estado);

    /** La alerta abierta de un tipo para un producto en una ubicación (hay como máximo una). */
    Optional<Alerta> findFirstByTipoAndEstadoAndUbicacionIdAndCodigoInterno(
            TipoAlerta tipo, EstadoAlerta estado, String ubicacionId, String codigoInterno);
}
