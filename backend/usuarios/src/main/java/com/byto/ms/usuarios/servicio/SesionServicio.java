package com.byto.ms.usuarios.servicio;

import com.byto.ms.usuarios.dto.Respuestas;
import com.byto.ms.usuarios.dto.UsuarioDto;
import com.byto.ms.usuarios.excepcion.NoAutenticadoException;
import com.byto.ms.usuarios.excepcion.NoEncontradoException;
import com.byto.ms.usuarios.excepcion.SinPermisoException;
import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.modelo.Sesion;
import com.byto.ms.usuarios.modelo.Usuario;
import com.byto.ms.usuarios.repositorio.SesionRepositorio;
import com.byto.ms.usuarios.repositorio.UsuarioRepositorio;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;

/**
 * Inicio y cierre de sesión, y "¿quién es el dueño de este token?".
 * Este último lo usa también el microservicio de inventario para saber quién le habla.
 */
@Service
public class SesionServicio {

    /** Una jornada de trabajo; después hay que volver a ingresar. */
    static final Duration DURACION_SESION = Duration.ofHours(12);

    private final UsuarioRepositorio usuarios;
    private final SesionRepositorio sesiones;
    private final PasswordEncoder codificador;
    private final SecureRandom azar;
    private final Clock reloj;

    public SesionServicio(UsuarioRepositorio usuarios, SesionRepositorio sesiones,
                          PasswordEncoder codificador, SecureRandom azar, Clock reloj) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.codificador = codificador;
        this.azar = azar;
        this.reloj = reloj;
    }

    /** " op-001 " → "OP-001": el ID se acepta en mayúsculas o minúsculas. */
    public static String normalizarId(String id) {
        return id.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Comprueba el PIN y crea una sesión.
     * El PIN se revisa ANTES que el estado de la cuenta: así quien no conoce el PIN no puede
     * averiguar si una cuenta está pendiente o desactivada.
     */
    @Transactional
    public Respuestas.Login iniciar(String usuarioId, String pin) {
        Usuario usuario = usuarios.findById(normalizarId(usuarioId))
                .orElseThrow(() -> new NoEncontradoException("NO_ENCONTRADO", "No existe ese usuario."));
        if (!codificador.matches(pin, usuario.getPinHash())) {
            throw new NoAutenticadoException("PIN_INCORRECTO", "PIN incorrecto.");
        }
        if (usuario.getEstado() == EstadoUsuario.PENDIENTE) {
            throw new SinPermisoException("CUENTA_PENDIENTE", "La cuenta espera la aprobación del Administrador.");
        }
        if (usuario.getEstado() == EstadoUsuario.INACTIVO) {
            throw new SinPermisoException("CUENTA_INACTIVA", "La cuenta está desactivada.");
        }
        Sesion sesion = new Sesion(nuevoToken(), usuario.getId(), reloj.instant().plus(DURACION_SESION));
        sesiones.save(sesion);
        return new Respuestas.Login(sesion.getToken(), UsuarioDto.desde(usuario));
    }

    /**
     * Devuelve el usuario dueño del token de la cabecera "Authorization: Bearer <token>".
     * Lanza 401 si no hay token, si no existe, si venció o si la cuenta ya no está activa.
     */
    @Transactional
    public Usuario usuarioDe(String cabeceraAutorizacion) {
        String token = extraerToken(cabeceraAutorizacion);
        Sesion sesion = sesiones.findById(token)
                .orElseThrow(() -> new NoAutenticadoException("SESION_INVALIDA", "La sesión no es válida."));
        if (sesion.expiro(reloj.instant())) {
            sesiones.delete(sesion);
            throw new NoAutenticadoException("SESION_EXPIRADA", "La sesión venció; vuelve a ingresar.");
        }
        return usuarios.findById(sesion.getUsuarioId())
                .filter(u -> u.getEstado() == EstadoUsuario.ACTIVO)
                .orElseThrow(() -> new NoAutenticadoException("SESION_INVALIDA", "La sesión no es válida."));
    }

    @Transactional
    public void cerrar(String cabeceraAutorizacion) {
        sesiones.deleteById(extraerToken(cabeceraAutorizacion));
    }

    private static String extraerToken(String cabecera) {
        String prefijo = "Bearer ";
        if (cabecera == null || !cabecera.startsWith(prefijo) || cabecera.length() == prefijo.length()) {
            throw new NoAutenticadoException("SIN_SESION", "Falta el token de sesión.");
        }
        return cabecera.substring(prefijo.length()).trim();
    }

    /** 32 bytes al azar en Base64 para URL: unos 43 caracteres imposibles de adivinar. */
    private String nuevoToken() {
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
