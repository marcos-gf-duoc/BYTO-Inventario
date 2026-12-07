package com.byto.ms.inventario.controlador;

import com.byto.ms.inventario.dto.Respuestas.ExistenciaDetalle;
import com.byto.ms.inventario.dto.Solicitudes.CambioEstadoUbicacion;
import com.byto.ms.inventario.modelo.Enums.EstadoStock;
import com.byto.ms.inventario.modelo.Ubicacion;
import com.byto.ms.inventario.seguridad.ClienteUsuarios;
import com.byto.ms.inventario.servicio.InventarioServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints 2 a 5. Cada método primero averigua quién llama (token → microservicio de
 * usuarios) y luego le pide al servicio la acción; el servicio revisa los permisos.
 */
@RestController
@RequestMapping("/api/v1/ubicaciones")
public class UbicacionControlador {

    private final ClienteUsuarios usuarios;
    private final InventarioServicio servicio;

    public UbicacionControlador(ClienteUsuarios usuarios, InventarioServicio servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    /** 2. GET /api/v1/ubicaciones — las ubicaciones del usuario (todas si es Gerente o Administrador). */
    @GetMapping
    public List<Ubicacion> listar(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        return servicio.ubicacionesDe(usuarios.usuarioDe(autorizacion));
    }

    /** 3. PATCH /api/v1/ubicaciones/{id} — { "activa": false }. Solo Administrador. */
    @PatchMapping("/{id}")
    public Ubicacion cambiarEstado(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                   @PathVariable String id, @Valid @RequestBody CambioEstadoUbicacion datos) {
        return servicio.cambiarEstado(usuarios.usuarioDe(autorizacion), id, datos.activa());
    }

    /** 4. GET /api/v1/ubicaciones/{id}/existencias?q=&estado= */
    @GetMapping("/{id}/existencias")
    public List<ExistenciaDetalle> existencias(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                               @PathVariable String id,
                                               @RequestParam(required = false) String q,
                                               @RequestParam(required = false) EstadoStock estado) {
        return servicio.existencias(usuarios.usuarioDe(autorizacion), id, q, estado);
    }

    /** 5. GET /api/v1/ubicaciones/{id}/existencias/{codigoInterno} */
    @GetMapping("/{id}/existencias/{codigoInterno}")
    public ExistenciaDetalle existencia(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                        @PathVariable String id, @PathVariable String codigoInterno) {
        return servicio.existencia(usuarios.usuarioDe(autorizacion), id, codigoInterno);
    }
}
