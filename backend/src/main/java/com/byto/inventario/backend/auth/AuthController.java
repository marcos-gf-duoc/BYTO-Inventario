package com.byto.inventario.backend.auth;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.byto.inventario.backend.usuario.Rol;
import com.byto.inventario.backend.usuario.Usuario;
import com.byto.inventario.backend.usuario.UsuarioRepository;

/**
 * Endpoints de registro e inicio de sesión.
 * Ruta base: /api/auth
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;

    public AuthController(UsuarioRepository repositorio, PasswordEncoder cifrador) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
    }

    // POST /api/auth/registro -> crea un usuario con rol OPERADOR.
    @PostMapping("/registro")
    public ResponseEntity<Object> registrar(@RequestBody RegistroRequest datos) {
        String error = validar(datos);
        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }

        String correo = datos.correo().trim().toLowerCase();
        if (repositorio.findByCorreo(correo).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("El correo ya está registrado");
        }

        // El registro público siempre crea un OPERADOR: nadie se puede dar rol de administrador.
        Usuario nuevo = new Usuario(
                datos.nombre().trim(),
                correo,
                cifrador.encode(datos.password()),
                Rol.OPERADOR);
        Usuario guardado = repositorio.save(nuevo);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioRespuesta.desde(guardado));
    }

    // POST /api/auth/login -> devuelve el usuario si el correo y la contraseña son correctos.
    @PostMapping("/login")
    public ResponseEntity<Object> iniciarSesion(@RequestBody LoginRequest datos) {
        if (datos.correo() == null || datos.password() == null) {
            return ResponseEntity.badRequest().body("Correo y contraseña son obligatorios");
        }

        Optional<Usuario> encontrado = repositorio.findByCorreo(datos.correo().trim().toLowerCase());

        // Mismo mensaje si falla el correo o la contraseña, para no dar pistas.
        if (encontrado.isEmpty()
                || !cifrador.matches(datos.password(), encontrado.get().getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Correo o contraseña incorrectos");
        }
        return ResponseEntity.ok(UsuarioRespuesta.desde(encontrado.get()));
    }

    // Devuelve un mensaje de error si los datos no son válidos, o null si están bien.
    private String validar(RegistroRequest d) {
        if (d.nombre() == null || d.nombre().isBlank()) {
            return "El nombre es obligatorio";
        }
        if (d.correo() == null || !d.correo().trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "El correo no es válido";
        }
        if (d.password() == null || d.password().length() < 6) {
            return "La contraseña debe tener al menos 6 caracteres";
        }
        // BCrypt solo considera los primeros 72 caracteres.
        if (d.password().length() > 72) {
            return "La contraseña no puede superar los 72 caracteres";
        }
        return null;
    }
}
