package com.byto.ms.inventario.controlador;

import com.byto.ms.inventario.dto.Respuestas.ResultadoMovimiento;
import com.byto.ms.inventario.dto.Solicitudes.NuevoMovimiento;
import com.byto.ms.inventario.modelo.Enums.TipoMovimiento;
import com.byto.ms.inventario.modelo.Movimiento;
import com.byto.ms.inventario.seguridad.ClienteUsuarios;
import com.byto.ms.inventario.servicio.MovimientoServicio;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/movimientos")
public class MovimientoControlador {

    private final ClienteUsuarios usuarios;
    private final MovimientoServicio servicio;

    public MovimientoControlador(ClienteUsuarios usuarios, MovimientoServicio servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    /** 7. POST /api/v1/movimientos — 201 Created con el movimiento y las alertas generadas. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResultadoMovimiento registrar(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                         @Valid @RequestBody NuevoMovimiento datos) {
        return servicio.registrar(usuarios.usuarioDe(autorizacion), datos);
    }

    /**
     * 8. GET /api/v1/movimientos?ubicacionId=&usuarioId=&tipo=&desde=&hasta=
     * Fechas en ISO-8601 UTC, por ejemplo 2026-10-16T00:00:00Z.
     */
    @GetMapping
    public List<Movimiento> historial(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                      @RequestParam(required = false) String ubicacionId,
                                      @RequestParam(required = false) String usuarioId,
                                      @RequestParam(required = false) TipoMovimiento tipo,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant desde,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant hasta) {
        return servicio.historial(usuarios.usuarioDe(autorizacion), ubicacionId, usuarioId, tipo, desde, hasta);
    }
}
