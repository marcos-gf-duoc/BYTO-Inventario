package com.byto.ms.usuarios.controlador;

import com.byto.ms.usuarios.dto.Solicitudes;
import com.byto.ms.usuarios.dto.UsuarioDto;
import com.byto.ms.usuarios.servicio.SesionServicio;
import com.byto.ms.usuarios.servicio.UsuarioServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Perfil propio: cualquier usuario con sesión, sobre su propia cuenta. */
@RestController
@RequestMapping("/api/v1/perfil")
public class PerfilControlador {

    private final SesionServicio sesiones;
    private final UsuarioServicio usuarios;

    public PerfilControlador(SesionServicio sesiones, UsuarioServicio usuarios) {
        this.sesiones = sesiones;
        this.usuarios = usuarios;
    }

    @GetMapping
    public UsuarioDto ver(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        return UsuarioDto.desde(sesiones.usuarioDe(autorizacion));
    }

    /** PUT /api/v1/perfil — cambiar la etiqueta visible. */
    @PutMapping
    public UsuarioDto editar(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                             @Valid @RequestBody Solicitudes.EditarPerfil datos) {
        return usuarios.editarPerfil(sesiones.usuarioDe(autorizacion), datos.etiqueta());
    }

    /** PUT /api/v1/perfil/pin — cambiar el PIN (pide el actual). */
    @PutMapping("/pin")
    public UsuarioDto cambiarPin(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                 @Valid @RequestBody Solicitudes.CambioPin datos) {
        return usuarios.cambiarPin(sesiones.usuarioDe(autorizacion), datos);
    }
}
