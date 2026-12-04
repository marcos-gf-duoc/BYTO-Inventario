package com.byto.inventario.backend.usuario;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.byto.inventario.backend.auth.UsuarioRespuesta;

/**
 * Gestión de usuarios por el administrador: listar y cambiar roles.
 * Cada petición debe traer las credenciales de un administrador en las cabeceras
 * X-Admin-Correo y X-Admin-Password. Así el backend verifica quién hace el cambio.
 * Ruta base: /api/usuarios
 */
@RestController
@RequestMapping("/api/usuarios")
public class GestionUsuariosController {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;

    public GestionUsuariosController(UsuarioRepository repositorio, PasswordEncoder cifrador) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
    }

    // GET /api/usuarios -> lista todos los usuarios (sin contraseñas).
    @GetMapping
    public ResponseEntity<Object> listar(
            @RequestHeader(value = "X-Admin-Correo", required = false) String correo,
            @RequestHeader(value = "X-Admin-Password", required = false) String password) {
        ResponseEntity<Object> error = verificarAdmin(correo, password);
        if (error != null) {
            return error;
        }
        List<UsuarioRespuesta> lista = repositorio.findAll().stream()
                .map(UsuarioRespuesta::desde)
                .toList();
        return ResponseEntity.ok(lista);
    }

    // PUT /api/usuarios/{id}/rol -> cambia el rol de un usuario.
    @PutMapping("/{id}/rol")
    public ResponseEntity<Object> cambiarRol(
            @PathVariable Long id,
            @RequestBody CambioRolRequest datos,
            @RequestHeader(value = "X-Admin-Correo", required = false) String correo,
            @RequestHeader(value = "X-Admin-Password", required = false) String password) {
        ResponseEntity<Object> error = verificarAdmin(correo, password);
        if (error != null) {
            return error;
        }

        Rol nuevoRol;
        try {
            nuevoRol = Rol.valueOf(datos.rol().trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            return ResponseEntity.badRequest()
                    .body("Rol no válido. Usa OPERADOR, ENCARGADO_BODEGA, GERENTE o ADMINISTRADOR");
        }

        Optional<Usuario> encontrado = repositorio.findById(id);
        if (encontrado.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("El usuario no existe");
        }

        Usuario usuario = encontrado.get();
        // Protección: el administrador no puede quitarse a sí mismo el rol de administrador,
        // porque podría dejar el sistema sin administradores.
        if (usuario.getCorreo().equals(correo.trim().toLowerCase())
                && nuevoRol != Rol.ADMINISTRADOR) {
            return ResponseEntity.badRequest().body("No puedes quitarte a ti mismo el rol de administrador");
        }

        usuario.setRol(nuevoRol);
        Usuario guardado = repositorio.save(usuario);
        return ResponseEntity.ok(UsuarioRespuesta.desde(guardado));
    }

    // Devuelve la respuesta de error si las credenciales no son de un administrador,
    // o null si todo está bien.
    //  401 = credenciales faltantes o incorrectas.
    //  403 = credenciales correctas, pero el usuario no es administrador.
    private ResponseEntity<Object> verificarAdmin(String correo, String password) {
        if (correo == null || password == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Faltan credenciales de administrador");
        }
        Optional<Usuario> admin = repositorio.findByCorreo(correo.trim().toLowerCase());
        if (admin.isEmpty() || !cifrador.matches(password, admin.get().getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales incorrectas");
        }
        if (admin.get().getRol() != Rol.ADMINISTRADOR) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Solo un administrador puede hacer esto");
        }
        return null;
    }
}
