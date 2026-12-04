package com.byto.inventario.backend.auth;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.byto.inventario.backend.usuario.Usuario;
import com.byto.inventario.backend.usuario.UsuarioRepository;

/**
 * Modificación de perfil: cambiar el nombre y, opcionalmente, la contraseña.
 * Ruta: PUT /api/auth/perfil/{id}
 */
@RestController
@RequestMapping("/api/auth/perfil")
public class PerfilController {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;

    public PerfilController(UsuarioRepository repositorio, PasswordEncoder cifrador) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> modificar(@PathVariable Long id, @RequestBody PerfilRequest datos) {
        Optional<Usuario> encontrado = repositorio.findById(id);
        if (encontrado.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("El usuario no existe");
        }

        // Cualquier cambio exige la contraseña actual, para que nadie cambie datos sin saberla.
        if (datos.passwordActual() == null) {
            return ResponseEntity.badRequest().body("Debes indicar tu contraseña actual");
        }
        Usuario usuario = encontrado.get();
        if (!cifrador.matches(datos.passwordActual(), usuario.getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("La contraseña actual no es correcta");
        }

        if (datos.nombre() != null) {
            if (datos.nombre().isBlank()) {
                return ResponseEntity.badRequest().body("El nombre no puede estar vacío");
            }
            usuario.setNombre(datos.nombre().trim());
        }

        // La nueva contraseña es opcional. Si viene, se valida y se guarda cifrada.
        if (datos.nuevaPassword() != null && !datos.nuevaPassword().isEmpty()) {
            int largo = datos.nuevaPassword().length();
            if (largo < 6 || largo > 72) {
                return ResponseEntity.badRequest().body("La nueva contraseña debe tener entre 6 y 72 caracteres");
            }
            usuario.setPasswordHash(cifrador.encode(datos.nuevaPassword()));
        }

        Usuario guardado = repositorio.save(usuario);
        return ResponseEntity.ok(UsuarioRespuesta.desde(guardado));
    }
}
