package com.byto.inventario.backend.auth;

import java.security.SecureRandom;
import java.time.LocalDateTime;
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
 * Endpoints de registro, inicio de sesión y recuperación de contraseña.
 * Ruta base: /api/auth
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // Los códigos de recuperación duran 10 minutos.
    private static final int MINUTOS_VALIDEZ_CODIGO = 10;

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;
    private final SecureRandom aleatorio = new SecureRandom();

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

    // POST /api/auth/recuperacion/solicitar -> genera un código y lo guarda con vencimiento.
    // SIMULACIÓN: en un sistema real el código llegaría por correo. Aquí se imprime en consola
    // y se devuelve en la respuesta para que la demo funcione sin servidor de correo.
    @PostMapping("/recuperacion/solicitar")
    public ResponseEntity<Object> solicitarCodigo(@RequestBody SolicitarCodigoRequest datos) {
        if (datos.correo() == null || datos.correo().isBlank()) {
            return ResponseEntity.badRequest().body("El correo es obligatorio");
        }

        Optional<Usuario> encontrado = repositorio.findByCorreo(datos.correo().trim().toLowerCase());
        if (encontrado.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No existe una cuenta con ese correo");
        }

        Usuario usuario = encontrado.get();
        // Código de 6 dígitos (000000 a 999999).
        String codigo = String.format("%06d", aleatorio.nextInt(1_000_000));
        usuario.setCodigoRecuperacion(codigo);
        usuario.setCodigoExpira(LocalDateTime.now().plusMinutes(MINUTOS_VALIDEZ_CODIGO));
        repositorio.save(usuario);

        System.out.println("Código de recuperación para " + usuario.getCorreo() + ": " + codigo);

        // El campo "codigo" se incluye solo porque es una simulación.
        return ResponseEntity.ok(new RespuestaCodigo(
                "Código generado (simulación). En un sistema real llegaría por correo.",
                codigo));
    }

    // POST /api/auth/recuperacion/confirmar -> cambia la contraseña si el código es válido.
    @PostMapping("/recuperacion/confirmar")
    public ResponseEntity<Object> confirmarRecuperacion(@RequestBody ConfirmarRecuperacionRequest datos) {
        if (datos.correo() == null || datos.codigo() == null || datos.nuevaPassword() == null) {
            return ResponseEntity.badRequest().body("Correo, código y nueva contraseña son obligatorios");
        }
        if (datos.nuevaPassword().length() < 6 || datos.nuevaPassword().length() > 72) {
            return ResponseEntity.badRequest().body("La contraseña debe tener entre 6 y 72 caracteres");
        }

        Optional<Usuario> encontrado = repositorio.findByCorreo(datos.correo().trim().toLowerCase());
        if (encontrado.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No existe una cuenta con ese correo");
        }

        Usuario usuario = encontrado.get();
        boolean sinCodigo = usuario.getCodigoRecuperacion() == null;
        // Si no hay código pendiente no se compara: llamar equals sobre null lanzaría
        // NullPointerException y el servidor respondería 500 en vez de 400.
        boolean noCoincide = sinCodigo || !usuario.getCodigoRecuperacion().equals(datos.codigo().trim());
        boolean vencido = usuario.getCodigoExpira() == null
                || usuario.getCodigoExpira().isBefore(LocalDateTime.now());

        if (sinCodigo || noCoincide || vencido) {
            return ResponseEntity.badRequest().body("Código inválido o vencido");
        }

        // Cambia la contraseña y borra el código para que no se pueda reutilizar.
        usuario.setPasswordHash(cifrador.encode(datos.nuevaPassword()));
        usuario.setCodigoRecuperacion(null);
        usuario.setCodigoExpira(null);
        repositorio.save(usuario);

        return ResponseEntity.ok("Contraseña actualizada");
    }

    // Devuelve un mensaje de error si los datos de registro no son válidos, o null si están bien.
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

    // Respuesta de la solicitud de código (solo para la simulación).
    private record RespuestaCodigo(String mensaje, String codigo) {
    }
}
