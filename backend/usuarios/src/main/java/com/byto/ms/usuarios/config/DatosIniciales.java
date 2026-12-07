package com.byto.ms.usuarios.config;

import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.modelo.Perfil;
import com.byto.ms.usuarios.modelo.Usuario;
import com.byto.ms.usuarios.repositorio.UsuarioRepositorio;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Primer arranque: si la tabla está vacía, crea los usuarios de demostración de
 * docs/decisiones_ET.md. En los siguientes arranques ya hay datos y no se toca nada.
 *
 * Los PIN son FICTICIOS y de demostración (se listan en la guía de demostración). Este es el
 * único lugar del backend donde aparecen en texto: en la base se guarda solo su hash BCrypt.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Instant CARGA_INICIAL = Instant.parse("2026-10-16T12:00:00Z");
    private static final List<String> TIENDAS_SANTIAGO = List.of("T-ST-1", "T-ST-2", "T-ST-3");

    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder codificador;

    public DatosIniciales(UsuarioRepositorio usuarios, PasswordEncoder codificador) {
        this.usuarios = usuarios;
        this.codificador = codificador;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() > 0) return;
        usuarios.saveAll(List.of(
                activo("OP-001", "Operario Santiago", Perfil.OPERADOR, "123456", TIENDAS_SANTIAGO, List.of()),
                activo("OP-002", "Operario La Serena", Perfil.OPERADOR, "123457",
                        List.of("T-LS-1", "T-LS-2", "T-LS-3"), List.of()),
                activo("EB-001", "Encargado Bodega Santiago", Perfil.ENCARGADO_BODEGA, "123458",
                        List.of("B-ST-1"), TIENDAS_SANTIAGO),
                activo("GE-001", "Gerente BYTO", Perfil.GERENTE, "123459", List.of(), List.of()),
                activo("AD-001", "Administrador BYTO", Perfil.ADMINISTRADOR, "123460", List.of(), List.of()),
                // Solicitud de registro sin aprobar, para demostrar el flujo del Administrador.
                new Usuario("OP-003", "Operario Concepción (solicitud)", Perfil.OPERADOR, EstadoUsuario.PENDIENTE,
                        codificador.encode("123461"), List.of(), List.of(), CARGA_INICIAL)
        ));
    }

    private Usuario activo(String id, String etiqueta, Perfil perfil, String pin,
                           List<String> trabajo, List<String> consulta) {
        return new Usuario(id, etiqueta, perfil, EstadoUsuario.ACTIVO, codificador.encode(pin),
                trabajo, consulta, CARGA_INICIAL);
    }
}
