package com.byto.ms.usuarios.servicio;

import com.byto.ms.usuarios.dto.Solicitudes;
import com.byto.ms.usuarios.dto.UsuarioDto;
import com.byto.ms.usuarios.excepcion.ConflictoException;
import com.byto.ms.usuarios.excepcion.DatosInvalidosException;
import com.byto.ms.usuarios.excepcion.NoAutenticadoException;
import com.byto.ms.usuarios.excepcion.SinPermisoException;
import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.modelo.Perfil;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del servicio de cuentas. Los repositorios se reemplazan por "mocks" de
 * Mockito: así se prueban solo las reglas, sin base de datos.
 */
class UsuarioServicioTest {

    private final PasswordEncoder codificador = new BCryptPasswordEncoder(4); // costo bajo: pruebas rápidas
    private UsuarioRepositorio usuarios;
    private SesionRepositorio sesiones;
    private UsuarioServicio servicio;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepositorio.class);
        sesiones = mock(SesionRepositorio.class);
        // save devuelve lo mismo que recibe, como haría la base de datos.
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        Clock reloj = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC);
        servicio = new UsuarioServicio(usuarios, sesiones, codificador, new SecureRandom(), reloj);
    }

    private Usuario usuario(String id, Perfil perfil, EstadoUsuario estado, String pin) {
        return new Usuario(id, "Etiqueta", perfil, estado, codificador.encode(pin), List.of(), List.of(), Instant.EPOCH);
    }

    private final Usuario admin = new Usuario("AD-001", "Admin", Perfil.ADMINISTRADOR, EstadoUsuario.ACTIVO,
            "x", List.of(), List.of(), Instant.EPOCH);

    // ---------- Registro ----------

    @Test
    void registroAsignaElSiguienteIdDelPerfilYQuedaPendiente() {
        when(usuarios.findByIdStartingWith("OP-")).thenReturn(List.of(
                usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "111111"),
                usuario("OP-002", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "111111")));

        UsuarioDto creado = servicio.registrar(new Solicitudes.Registro(Perfil.OPERADOR, " Nuevo ", "482915", "482915"));

        assertEquals("OP-003", creado.id());
        assertEquals("Nuevo", creado.etiqueta());
        assertEquals(EstadoUsuario.PENDIENTE, creado.estado());
    }

    @Test
    void registroNoGuardaElPinEnTextoPlano() {
        when(usuarios.findByIdStartingWith("EB-")).thenReturn(List.of());
        servicio.registrar(new Solicitudes.Registro(Perfil.ENCARGADO_BODEGA, "Nuevo", "482915", "482915"));

        verify(usuarios).save(org.mockito.ArgumentMatchers.argThat(u ->
                !u.getPinHash().contains("482915") && codificador.matches("482915", u.getPinHash())));
    }

    @Test
    void registroRechazaElPerfilAdministrador() {
        var error = assertThrows(DatosInvalidosException.class, () ->
                servicio.registrar(new Solicitudes.Registro(Perfil.ADMINISTRADOR, "Nuevo", "482915", "482915")));
        assertEquals("PERFIL_NO_PERMITIDO", error.getCodigo());
    }

    @Test
    void registroRechazaConfirmacionDistinta() {
        var error = assertThrows(DatosInvalidosException.class, () ->
                servicio.registrar(new Solicitudes.Registro(Perfil.OPERADOR, "Nuevo", "654321", "000000")));
        assertEquals("PIN_NO_COINCIDE", error.getCodigo());
    }

    // ---------- Recuperación ----------

    @Test
    void recuperacionMarcaLaCuentaActiva() {
        Usuario op = usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "123456");
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(op));

        servicio.solicitarRecuperacion(" op-001 ");

        assertTrue(op.isSolicitaRestablecimiento());
    }

    @Test
    void recuperacionDeUnIdInexistenteNoFallaNiGuarda() {
        when(usuarios.findById("XX-999")).thenReturn(Optional.empty());
        servicio.solicitarRecuperacion("XX-999");
        verify(usuarios, never()).save(any());
    }

    // ---------- Cambio de PIN ----------

    @Test
    void cambioDePinExigeElPinActual() {
        Usuario op = usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "123456");
        var error = assertThrows(NoAutenticadoException.class, () ->
                servicio.cambiarPin(op, new Solicitudes.CambioPin("999999", "590374", "590374")));
        assertEquals("PIN_INCORRECTO", error.getCodigo());
    }

    @Test
    void cambioDePinRechazaRepetirElActual() {
        Usuario op = usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "123456");
        var error = assertThrows(DatosInvalidosException.class, () ->
                servicio.cambiarPin(op, new Solicitudes.CambioPin("123456", "123456", "123456")));
        assertEquals("PIN_REPETIDO", error.getCodigo());
    }

    @Test
    void cambioDePinCorrectoQuitaLaObligacionDeCambiarlo() {
        Usuario op = usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "123456");
        op.setDebeCambiarPin(true);

        servicio.cambiarPin(op, new Solicitudes.CambioPin("123456", "590374", "590374"));

        assertFalse(op.isDebeCambiarPin());
        assertTrue(codificador.matches("590374", op.getPinHash()));
    }

    // ---------- Administración ----------

    @Test
    void soloElAdministradorPuedeListarCuentas() {
        Usuario gerente = usuario("GE-001", Perfil.GERENTE, EstadoUsuario.ACTIVO, "123459");
        var error = assertThrows(SinPermisoException.class, () -> servicio.listar(gerente, null, false));
        assertEquals("SIN_PERMISO", error.getCodigo());
    }

    @Test
    void aprobarUnOperadorExigeAlMenosUnaTienda() {
        when(usuarios.findById("OP-003")).thenReturn(Optional.of(usuario("OP-003", Perfil.OPERADOR, EstadoUsuario.PENDIENTE, "123461")));
        var error = assertThrows(DatosInvalidosException.class, () ->
                servicio.actualizar(admin, "OP-003", new Solicitudes.ActualizarUsuario(EstadoUsuario.ACTIVO, List.of(), null)));
        assertEquals("UBICACIONES_OBLIGATORIAS", error.getCodigo());
    }

    @Test
    void aUnOperadorNoSeLeAsignaUnaBodega() {
        when(usuarios.findById("OP-003")).thenReturn(Optional.of(usuario("OP-003", Perfil.OPERADOR, EstadoUsuario.PENDIENTE, "123461")));
        var error = assertThrows(DatosInvalidosException.class, () ->
                servicio.actualizar(admin, "OP-003", new Solicitudes.ActualizarUsuario(EstadoUsuario.ACTIVO, List.of("B-CC-1"), null)));
        assertEquals("UBICACION_INVALIDA", error.getCodigo());
    }

    @Test
    void aprobarUnOperadorLoActivaConSusTiendas() {
        when(usuarios.findById("OP-003")).thenReturn(Optional.of(usuario("OP-003", Perfil.OPERADOR, EstadoUsuario.PENDIENTE, "123461")));

        UsuarioDto aprobado = servicio.actualizar(admin, "op-003",
                new Solicitudes.ActualizarUsuario(EstadoUsuario.ACTIVO, List.of("t-cc-1", "T-CC-2"), null));

        assertEquals(EstadoUsuario.ACTIVO, aprobado.estado());
        assertEquals(List.of("T-CC-1", "T-CC-2"), aprobado.ubicacionesIds());
    }

    @Test
    void desactivarUnaCuentaCierraSusSesiones() {
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "123456")));
        servicio.actualizar(admin, "OP-001", new Solicitudes.ActualizarUsuario(EstadoUsuario.INACTIVO, List.of("T-ST-1"), null));
        verify(sesiones).deleteByUsuarioId("OP-001");
    }

    @Test
    void lasCuentasDeAdministradorEstanProtegidas() {
        when(usuarios.findById("AD-001")).thenReturn(Optional.of(admin));
        var error = assertThrows(ConflictoException.class, () ->
                servicio.actualizar(admin, "AD-001", new Solicitudes.ActualizarUsuario(EstadoUsuario.INACTIVO, null, null)));
        assertEquals("USUARIO_PROTEGIDO", error.getCodigo());
    }

    @Test
    void soloSeEliminanSolicitudesPendientes() {
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "123456")));
        var error = assertThrows(ConflictoException.class, () -> servicio.rechazar(admin, "OP-001"));
        assertEquals("SOLO_PENDIENTES", error.getCodigo());
    }

    @Test
    void pinTemporalTieneSeisDigitosYObligaACambiarlo() {
        Usuario op = usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "123456");
        op.setSolicitaRestablecimiento(true);
        when(usuarios.findById("OP-001")).thenReturn(Optional.of(op));

        var respuesta = servicio.generarPinTemporal(admin, "OP-001");

        assertTrue(respuesta.pinTemporal().matches("\\d{6}"));
        assertTrue(codificador.matches(respuesta.pinTemporal(), op.getPinHash()));
        assertTrue(op.isDebeCambiarPin());
        assertFalse(op.isSolicitaRestablecimiento());
        verify(sesiones).deleteByUsuarioId("OP-001");
    }

    // ---------- PIN débil ----------

    @Test
    void reconoceLosPinDebiles() {
        for (String debil : new String[]{"111111", "123456", "654321", "000000", "456789"}) {
            assertTrue(UsuarioServicio.esPinDebil(debil), debil);
        }
        for (String seguro : new String[]{"482915", "120934", "112233"}) {
            assertFalse(UsuarioServicio.esPinDebil(seguro), seguro);
        }
    }

    @Test
    void registroRechazaUnPinDebil() {
        var error = assertThrows(DatosInvalidosException.class, () ->
                servicio.registrar(new Solicitudes.Registro(Perfil.OPERADOR, "Nuevo", "111111", "111111")));
        assertEquals("PIN_DEBIL", error.getCodigo());
    }

    @Test
    void cambioDePinRechazaUnPinDebil() {
        Usuario op = usuario("OP-001", Perfil.OPERADOR, EstadoUsuario.ACTIVO, "590374");
        var error = assertThrows(DatosInvalidosException.class, () ->
                servicio.cambiarPin(op, new Solicitudes.CambioPin("590374", "123456", "123456")));
        assertEquals("PIN_DEBIL", error.getCodigo());
    }
}
