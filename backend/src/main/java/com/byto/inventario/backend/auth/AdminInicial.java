package com.byto.inventario.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.byto.inventario.backend.usuario.Rol;
import com.byto.inventario.backend.usuario.Usuario;
import com.byto.inventario.backend.usuario.UsuarioRepository;

/**
 * Crea el primer administrador al arrancar, solo si todavía no hay usuarios.
 * El correo y la contraseña vienen de las variables de entorno
 * ADMIN_CORREO y ADMIN_PASSWORD, así no quedan escritos en el repositorio.
 */
@Component
public class AdminInicial implements CommandLineRunner {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;
    private final String correo;
    private final String password;

    public AdminInicial(UsuarioRepository repositorio,
                        PasswordEncoder cifrador,
                        @Value("${ADMIN_CORREO:}") String correo,
                        @Value("${ADMIN_PASSWORD:}") String password) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.correo = correo;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        // Si ya existen usuarios, no se hace nada.
        if (repositorio.count() > 0) {
            return;
        }
        if (correo.isBlank() || password.isBlank()) {
            System.out.println("Aviso: no hay usuarios y faltan ADMIN_CORREO / ADMIN_PASSWORD; no se creó administrador.");
            return;
        }
        Usuario admin = new Usuario("Administrador", correo.trim().toLowerCase(),
                cifrador.encode(password), Rol.ADMINISTRADOR);
        repositorio.save(admin);
        System.out.println("Administrador inicial creado: " + admin.getCorreo());
    }
}
