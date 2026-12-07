package com.byto.ms.inventario.controlador;

import com.byto.ms.inventario.modelo.Producto;
import com.byto.ms.inventario.seguridad.ClienteUsuarios;
import com.byto.ms.inventario.servicio.InventarioServicio;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/productos")
public class ProductoControlador {

    private final ClienteUsuarios usuarios;
    private final InventarioServicio servicio;

    public ProductoControlador(ClienteUsuarios usuarios, InventarioServicio servicio) {
        this.usuarios = usuarios;
        this.servicio = servicio;
    }

    /** GET /api/v1/productos — catálogo completo (nombres para el historial y los reportes). */
    @GetMapping
    public List<Producto> catalogo(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        usuarios.usuarioDe(autorizacion);
        return servicio.catalogo();
    }

    /** 6. GET /api/v1/productos/ean/{ean} — búsqueda por código de barras (404 si no existe). */
    @GetMapping("/ean/{ean}")
    public Producto porEan(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion, @PathVariable String ean) {
        usuarios.usuarioDe(autorizacion);
        return servicio.productoPorEan(ean);
    }
}
