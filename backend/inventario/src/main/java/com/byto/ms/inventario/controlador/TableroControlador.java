package com.byto.ms.inventario.controlador;

import com.byto.ms.inventario.dto.Respuestas.Tablero;
import com.byto.ms.inventario.seguridad.ClienteUsuarios;
import com.byto.ms.inventario.servicio.InventarioServicio;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TableroControlador {

    private final ClienteUsuarios usuarios;
    private final InventarioServicio servicio;

    public TableroControlador(ClienteUsuarios usuarios, InventarioServicio servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    /** 12. GET /api/v1/tablero — solo Gerente. */
    @GetMapping("/api/v1/tablero")
    public Tablero tablero(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        return servicio.tablero(usuarios.usuarioDe(autorizacion));
    }
}
