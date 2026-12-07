package com.byto.ms.inventario.repositorio;

import com.byto.ms.inventario.modelo.Enums.TipoMovimiento;
import com.byto.ms.inventario.modelo.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface MovimientoRepositorio extends JpaRepository<Movimiento, String> {

    /**
     * Historial filtrado (endpoint 8). Cada "(:x is null or ...)" se cumple solo cuando ese
     * filtro no viene, así una sola consulta sirve para cualquier combinación. Fechas inclusivas.
     */
    @Query("""
            select m from Movimiento m
            where (:ubicacionId is null or m.ubicacionId = :ubicacionId)
              and (:operadorId is null or m.operadorId = :operadorId)
              and (:tipo is null or m.tipo = :tipo)
              and (:desde is null or m.fechaUtc >= :desde)
              and (:hasta is null or m.fechaUtc <= :hasta)
            order by m.fechaUtc desc, m.id asc
            """)
    List<Movimiento> filtrar(@Param("ubicacionId") String ubicacionId,
                             @Param("operadorId") String operadorId,
                             @Param("tipo") TipoMovimiento tipo,
                             @Param("desde") Instant desde,
                             @Param("hasta") Instant hasta);
}
