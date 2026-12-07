package com.byto.ms.usuarios.controlador;

import com.byto.ms.usuarios.dto.Respuestas;
import com.byto.ms.usuarios.dto.Solicitudes;
import com.byto.ms.usuarios.dto.UsuarioDto;
import com.byto.ms.usuarios.servicio.SesionServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rutas de la sesión. El controlador solo traduce HTTP ↔ Java: recibe el JSON, llama al
 * servicio (donde están las reglas) y devuelve la respuesta.
 */
@RestController
@RequestMapping("/api/v1/sesion")
public class SesionControlador {

    private final SesionServicio servicio;

    public SesionControlador(SesionServicio servicio) {
        this.servicio = servicio;
    }

    /** POST /api/v1/sesion — iniciar sesión con ID y PIN. */
    @PostMapping
    public Respuestas.Login iniciar(@Valid @RequestBody Solicitudes.Login datos) {
        return servicio.iniciar(datos.usuarioId(), datos.pin());
    }

    /** GET /api/v1/sesion — dueño del token. Lo usan la app y el microservicio de inventario. */
    @GetMapping
    public UsuarioDto actual(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        return UsuarioDto.desde(servicio.usuarioDe(autorizacion));
    }

    /** DELETE /api/v1/sesion — cerrar sesión (el token deja de servir). */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cerrar(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        servicio.cerrar(autorizacion);
    }
}
