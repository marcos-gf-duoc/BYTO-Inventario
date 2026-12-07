package com.byto.ms.usuarios.controlador;

import com.byto.ms.usuarios.dto.Respuestas;
import com.byto.ms.usuarios.dto.Solicitudes;
import com.byto.ms.usuarios.dto.UsuarioDto;
import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.servicio.SesionServicio;
import com.byto.ms.usuarios.servicio.UsuarioServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRUD de cuentas:
 * - Crear: POST /registro (sin sesión; queda pendiente).
 * - Leer: GET / y GET /{id} (Administrador), GET /operadores (Encargado y Gerente).
 * - Actualizar: PUT /{id} (Administrador: aprobar, desactivar, asignar ubicaciones).
 * - Eliminar: DELETE /{id} (Administrador: rechazar una solicitud pendiente).
 */
@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioControlador {

    private final SesionServicio sesiones;
    private final UsuarioServicio usuarios;

    public UsuarioControlador(SesionServicio sesiones, UsuarioServicio usuarios) {
        this.sesiones = sesiones;
        this.usuarios = usuarios;
    }

    // ---------- Sin sesión ----------

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto registrar(@Valid @RequestBody Solicitudes.Registro datos) {
        return usuarios.registrar(datos);
    }

    /** 202 Accepted siempre (exista o no el ID): no revela qué cuentas existen. */
    @PostMapping("/recuperacion")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Respuestas.Mensaje recuperar(@Valid @RequestBody Solicitudes.Recuperacion datos) {
        usuarios.solicitarRecuperacion(datos.usuarioId());
        return new Respuestas.Mensaje("Si la cuenta existe, el Administrador recibirá la solicitud.");
    }

    // ---------- Encargado y Gerente ----------

    @GetMapping("/operadores")
    public List<String> operadores(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        return usuarios.operadoresActivos(sesiones.usuarioDe(autorizacion));
    }

    // ---------- Administrador ----------

    /**
     * GET /api/v1/usuarios?estado=PENDIENTE — filtra por estado.
     * GET /api/v1/usuarios?solicitudesPin=true — cuentas que pidieron recuperar el PIN.
     */
    @GetMapping
    public List<UsuarioDto> listar(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                   @RequestParam(required = false) EstadoUsuario estado,
                                   @RequestParam(defaultValue = "false") boolean solicitudesPin) {
        return usuarios.listar(sesiones.usuarioDe(autorizacion), estado, solicitudesPin);
    }

    @GetMapping("/{id}")
    public UsuarioDto obtener(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                              @PathVariable String id) {
        return usuarios.obtener(sesiones.usuarioDe(autorizacion), id);
    }

    @PutMapping("/{id}")
    public UsuarioDto actualizar(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                 @PathVariable String id,
                                 @Valid @RequestBody Solicitudes.ActualizarUsuario datos) {
        return usuarios.actualizar(sesiones.usuarioDe(autorizacion), id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rechazar(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                         @PathVariable String id) {
        usuarios.rechazar(sesiones.usuarioDe(autorizacion), id);
    }

    @PostMapping("/{id}/pin-temporal")
    public Respuestas.PinTemporal pinTemporal(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                              @PathVariable String id) {
        return usuarios.generarPinTemporal(sesiones.usuarioDe(autorizacion), id);
    }
}
