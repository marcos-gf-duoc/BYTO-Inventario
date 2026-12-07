package com.byto.ms.usuarios.servicio;

import com.byto.ms.usuarios.excepcion.NoAutenticadoException;
import com.byto.ms.usuarios.excepcion.NoEncontradoException;
import com.byto.ms.usuarios.excepcion.SinPermisoException;
import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.modelo.Perfil;
import com.byto.ms.usuarios.modelo.Sesion;
import com.byto.ms.usuarios.modelo.Usuario;
import com.byto.ms.usuarios.repositorio.SesionRepositorio;
import com.byto.ms.usuarios.repositorio.UsuarioRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SesionServicioTest {

    private static final Instant AHORA = Instant.parse("2026-12-07T12:00:00Z");

    private final PasswordEncoder codificador = new BCryptPasswordEncoder(4);
    private UsuarioRepositorio usuarios;
    private SesionRepositorio sesiones;
    private SesionServicio servicio;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepositorio.class);
        sesiones = mock(SesionRepositorio.class);
        servicio = new SesionServicio(usuarios, sesiones, codificador, new SecureRandom(),
                Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    private Usuario cuenta(EstadoUsuario estado) {
        return new Usuario("OP-001", "Operario", Perfil.OPERADOR, estado, codificador.encode("123456"),
                List.of("T-ST-1"), List.of(), Instant.EPOCH);
    }

    @Test
    void loginCorrectoEntregaUnTokenYElUsuarioSinPin() {
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(cuenta(EstadoUsuario.ACTIVO)));

        var respuesta = servicio.iniciar(" op-001 ", "123456");

        assertTrue(respuesta.token().length() >= 40);
        assertEquals("OP-001", respuesta.usuario().id());
        verify(sesiones).save(any(Sesion.class));
    }

    @Test
    void usuarioInexistenteDaNoEncontrado() {
        when(usuarios.findById("XX-999")).thenReturn(Optional.empty());
        var error = assertThrows(NoEncontradoException.class, () -> servicio.iniciar("XX-999", "123456"));
        assertEquals("NO_ENCONTRADO", error.getCodigo());
    }

    @Test
    void pinIncorrectoDa401() {
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(cuenta(EstadoUsuario.ACTIVO)));
        var error = assertThrows(NoAutenticadoException.class, () -> servicio.iniciar("OP-001", "000000"));
        assertEquals("PIN_INCORRECTO", error.getCodigo());
    }

    @Test
    void cuentaPendienteNoPuedeIngresar() {
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(cuenta(EstadoUsuario.PENDIENTE)));
        var error = assertThrows(SinPermisoException.class, () -> servicio.iniciar("OP-001", "123456"));
        assertEquals("CUENTA_PENDIENTE", error.getCodigo());
    }

    @Test
    void cuentaPendienteConPinIncorrectoNoRevelaSuEstado() {
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(cuenta(EstadoUsuario.PENDIENTE)));
        var error = assertThrows(NoAutenticadoException.class, () -> servicio.iniciar("OP-001", "000000"));
        assertEquals("PIN_INCORRECTO", error.getCodigo());
    }

    @Test
    void sinCabeceraBearerDaSinSesion() {
        var error = assertThrows(NoAutenticadoException.class, () -> servicio.usuarioDe("Basic abc"));
        assertEquals("SIN_SESION", error.getCodigo());
    }

    @Test
    void tokenVencidoSeBorraYDaSesionExpirada() {
        Sesion vencida = new Sesion("tok", "OP-001", AHORA.minusSeconds(1));
        when(sesiones.findById("tok")).thenReturn(Optional.of(vencida));

        var error = assertThrows(NoAutenticadoException.class, () -> servicio.usuarioDe("Bearer tok"));

        assertEquals("SESION_EXPIRADA", error.getCodigo());
        verify(sesiones).delete(vencida);
    }

    @Test
    void tokenValidoDevuelveSuUsuario() {
        when(sesiones.findById("tok")).thenReturn(Optional.of(new Sesion("tok", "OP-001", AHORA.plusSeconds(60))));
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(cuenta(EstadoUsuario.ACTIVO)));

        assertEquals("OP-001", servicio.usuarioDe("Bearer tok").getId());
    }
}
