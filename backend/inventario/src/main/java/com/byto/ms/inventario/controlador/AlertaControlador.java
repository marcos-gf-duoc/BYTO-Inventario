package com.byto.ms.inventario.controlador;

import com.byto.ms.inventario.dto.Solicitudes.CambioEstadoAlerta;
import com.byto.ms.inventario.dto.Solicitudes.NuevaReposicion;
import com.byto.ms.inventario.modelo.Alerta;
import com.byto.ms.inventario.modelo.Enums.EstadoAlerta;
import com.byto.ms.inventario.modelo.Enums.TipoAlerta;
import com.byto.ms.inventario.seguridad.ClienteUsuarios;
import com.byto.ms.inventario.servicio.AlertaServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/alertas")
public class AlertaControlador {

    private final ClienteUsuarios usuarios;
    private final AlertaServicio servicio;

    public AlertaControlador(ClienteUsuarios usuarios, AlertaServicio servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    /** 9. GET /api/v1/alertas?ubicacionId=&tipo=&estado= */
    @GetMapping
    public List<Alerta> listar(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                               @RequestParam(required = false) String ubicacionId,
                               @RequestParam(required = false) TipoAlerta tipo,
                               @RequestParam(required = false) EstadoAlerta estado) {
        return servicio.listar(usuarios.usuarioDe(autorizacion), ubicacionId, tipo, estado);
    }

    /** 10. POST /api/v1/alertas/reposicion — solo Encargado de bodega. */
    @PostMapping("/reposicion")
    @ResponseStatus(HttpStatus.CREATED)
    public Alerta declararReposicion(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                     @Valid @RequestBody NuevaReposicion datos) {
        return servicio.declararReposicion(usuarios.usuarioDe(autorizacion),
                datos.ubicacionId(), datos.codigoInterno(), datos.observacion());
    }

    /** 11. PATCH /api/v1/alertas/{id} — { "estado": "REVISADA" }. */
    @PatchMapping("/{id}")
    public Alerta marcarRevisado(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                 @PathVariable String id, @Valid @RequestBody CambioEstadoAlerta datos) {
        return servicio.marcarRevisado(usuarios.usuarioDe(autorizacion), id, datos.estado());
    }
}
