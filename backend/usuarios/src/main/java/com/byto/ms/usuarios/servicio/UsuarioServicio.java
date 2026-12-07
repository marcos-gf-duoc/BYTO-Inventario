package com.byto.ms.usuarios.servicio;

import com.byto.ms.usuarios.dto.Respuestas;
import com.byto.ms.usuarios.dto.Solicitudes;
import com.byto.ms.usuarios.dto.UsuarioDto;
import com.byto.ms.usuarios.excepcion.ConflictoException;
import com.byto.ms.usuarios.excepcion.DatosInvalidosException;
import com.byto.ms.usuarios.excepcion.NoAutenticadoException;
import com.byto.ms.usuarios.excepcion.NoEncontradoException;
import com.byto.ms.usuarios.excepcion.SinPermisoException;
import com.byto.ms.usuarios.modelo.EstadoUsuario;
import com.byto.ms.usuarios.modelo.Perfil;
import com.byto.ms.usuarios.modelo.Usuario;
import com.byto.ms.usuarios.repositorio.SesionRepositorio;
import com.byto.ms.usuarios.repositorio.UsuarioRepositorio;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Reglas de las cuentas (docs/decisiones_ET.md, "Flujos de usuario"): registro, recuperación
 * de PIN, perfil propio y administración de cuentas.
 *
 * Los permisos se revisan aquí, en el servidor, y no solo en la app: ocultar un botón no
 * impide que alguien llame al endpoint directamente.
 */
@Service
public class UsuarioServicio {

    /** Formato de ID de ubicación: T-ST-1 (tienda) o B-LS-1 (bodega). */
    private static final Pattern ID_UBICACION = Pattern.compile("^[TB]-(ST|LS|CC)-\\d+$");

    private final UsuarioRepositorio usuarios;
    private final SesionRepositorio sesiones;
    private final PasswordEncoder codificador;
    private final SecureRandom azar;
    private final Clock reloj;

    public UsuarioServicio(UsuarioRepositorio usuarios, SesionRepositorio sesiones,
                           PasswordEncoder codificador, SecureRandom azar, Clock reloj) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.codificador = codificador;
        this.azar = azar;
        this.reloj = reloj;
    }

    // ---------- Sin sesión: registro y recuperación ----------

    /**
     * Crea una cuenta PENDIENTE con el siguiente ID del perfil (OP-003, EB-002...).
     * El perfil Administrador no se puede solicitar: evita pedir privilegios de sistema.
     */
    @Transactional
    public UsuarioDto registrar(Solicitudes.Registro datos) {
        if (datos.perfil() == Perfil.ADMINISTRADOR) {
            throw new DatosInvalidosException("PERFIL_NO_PERMITIDO", "El perfil Administrador no se puede solicitar.");
        }
        if (!datos.pin().equals(datos.pinConfirmacion())) {
            throw new DatosInvalidosException("PIN_NO_COINCIDE", "La confirmación no coincide con el PIN.");
        }
        exigirPinSeguro(datos.pin());
        Usuario nuevo = new Usuario(siguienteId(datos.perfil()), datos.etiqueta().trim(), datos.perfil(),
                EstadoUsuario.PENDIENTE, codificador.encode(datos.pin()), List.of(), List.of(), reloj.instant());
        return UsuarioDto.desde(usuarios.save(nuevo));
    }

    /**
     * Marca la cuenta para que el Administrador le genere un PIN temporal.
     * No informa si el ID existe: la respuesta es la misma, para no revelar qué cuentas hay.
     */
    @Transactional
    public void solicitarRecuperacion(String usuarioId) {
        usuarios.findById(SesionServicio.normalizarId(usuarioId))
                .filter(u -> u.getEstado() == EstadoUsuario.ACTIVO)
                .ifPresent(u -> {
                    u.setSolicitaRestablecimiento(true);
                    usuarios.save(u);
                });
    }

    // ---------- Con sesión: perfil propio ----------

    @Transactional
    public UsuarioDto editarPerfil(Usuario usuario, String etiqueta) {
        usuario.setEtiqueta(etiqueta.trim());
        return UsuarioDto.desde(usuarios.save(usuario));
    }

    /** Pide el PIN actual: si alguien toma el teléfono con la sesión abierta, no puede cambiarlo. */
    @Transactional
    public UsuarioDto cambiarPin(Usuario usuario, Solicitudes.CambioPin datos) {
        if (!codificador.matches(datos.pinActual(), usuario.getPinHash())) {
            throw new NoAutenticadoException("PIN_INCORRECTO", "El PIN actual no es correcto.");
        }
        if (!datos.pinNuevo().equals(datos.pinConfirmacion())) {
            throw new DatosInvalidosException("PIN_NO_COINCIDE", "La confirmación no coincide con el PIN nuevo.");
        }
        if (datos.pinNuevo().equals(datos.pinActual())) {
            throw new DatosInvalidosException("PIN_REPETIDO", "El PIN nuevo debe ser distinto del actual.");
        }
        exigirPinSeguro(datos.pinNuevo());
        usuario.setPinHash(codificador.encode(datos.pinNuevo()));
        usuario.setDebeCambiarPin(false);
        return UsuarioDto.desde(usuarios.save(usuario));
    }

    /** IDs de los operadores activos (filtro de operador del historial). */
    public List<String> operadoresActivos(Usuario quienPide) {
        exigirPerfil(quienPide, Perfil.ENCARGADO_BODEGA, Perfil.GERENTE);
        return usuarios.findByPerfilAndEstadoOrderByIdAsc(Perfil.OPERADOR, EstadoUsuario.ACTIVO)
                .stream().map(Usuario::getId).toList();
    }

    // ---------- Solo Administrador ----------

    /** @param estado null = todos; con "solicitudes" se listan las de recuperación de PIN. */
    public List<UsuarioDto> listar(Usuario admin, EstadoUsuario estado, boolean soloSolicitudesPin) {
        exigirPerfil(admin, Perfil.ADMINISTRADOR);
        List<Usuario> lista;
        if (soloSolicitudesPin) {
            lista = usuarios.findBySolicitaRestablecimientoTrueOrderByIdAsc();
        } else if (estado != null) {
            lista = usuarios.findByEstadoOrderByIdAsc(estado);
        } else {
            lista = usuarios.findAll().stream().sorted((a, b) -> a.getId().compareTo(b.getId())).toList();
        }
        return lista.stream().map(UsuarioDto::desde).toList();
    }

    public UsuarioDto obtener(Usuario admin, String id) {
        exigirPerfil(admin, Perfil.ADMINISTRADOR);
        return UsuarioDto.desde(buscar(id));
    }

    /**
     * Aprueba, reactiva o desactiva una cuenta y le asigna ubicaciones.
     * - Operador: tiendas donde trabaja. Encargado: su bodega y las tiendas que consulta.
     * - Gerente: ve todo, no lleva ubicaciones.
     * Al desactivar, se cierran sus sesiones abiertas.
     */
    @Transactional
    public UsuarioDto actualizar(Usuario admin, String id, Solicitudes.ActualizarUsuario datos) {
        exigirPerfil(admin, Perfil.ADMINISTRADOR);
        Usuario usuario = buscarModificable(id);
        if (datos.estado() == EstadoUsuario.PENDIENTE) {
            throw new DatosInvalidosException("ESTADO_INVALIDO", "Una cuenta no puede volver a quedar pendiente.");
        }
        List<String> trabajo = limpiar(datos.ubicacionesIds());
        List<String> consulta = limpiar(datos.ubicacionesConsultaIds());
        switch (usuario.getPerfil()) {
            case OPERADOR -> validarUbicaciones(trabajo, 'T', datos.estado());
            case ENCARGADO_BODEGA -> {
                validarUbicaciones(trabajo, 'B', datos.estado());
                validarUbicaciones(consulta, 'T', EstadoUsuario.INACTIVO); // opcionales
            }
            default -> { // GERENTE: todas, sin lista
                trabajo = List.of();
                consulta = List.of();
            }
        }
        usuario.setEstado(datos.estado());
        usuario.setUbicacionesIds(trabajo);
        usuario.setUbicacionesConsultaIds(usuario.getPerfil() == Perfil.ENCARGADO_BODEGA ? consulta : List.of());
        if (datos.estado() == EstadoUsuario.INACTIVO) {
            sesiones.deleteByUsuarioId(usuario.getId());
        }
        return UsuarioDto.desde(usuarios.save(usuario));
    }

    /**
     * Rechaza (borra) una solicitud de registro. Solo cuentas pendientes: una cuenta que ya
     * trabajó aparece en el historial de movimientos, por eso se desactiva y no se borra.
     */
    @Transactional
    public void rechazar(Usuario admin, String id) {
        exigirPerfil(admin, Perfil.ADMINISTRADOR);
        Usuario usuario = buscarModificable(id);
        if (usuario.getEstado() != EstadoUsuario.PENDIENTE) {
            throw new ConflictoException("SOLO_PENDIENTES", "Solo se pueden eliminar solicitudes pendientes; las cuentas activas se desactivan.");
        }
        usuarios.delete(usuario);
    }

    /**
     * Genera un PIN temporal de 6 dígitos al azar, que se muestra una sola vez.
     * Cierra las sesiones de la cuenta y la obliga a cambiarlo al ingresar.
     */
    @Transactional
    public Respuestas.PinTemporal generarPinTemporal(Usuario admin, String id) {
        exigirPerfil(admin, Perfil.ADMINISTRADOR);
        Usuario usuario = buscarModificable(id);
        if (usuario.getEstado() != EstadoUsuario.ACTIVO) {
            throw new ConflictoException("CUENTA_NO_ACTIVA", "Solo se restablece el PIN de cuentas activas.");
        }
        String pin = String.format(Locale.ROOT, "%06d", azar.nextInt(1_000_000));
        usuario.setPinHash(codificador.encode(pin));
        usuario.setDebeCambiarPin(true);
        usuario.setSolicitaRestablecimiento(false);
        usuarios.save(usuario);
        sesiones.deleteByUsuarioId(usuario.getId());
        return new Respuestas.PinTemporal(usuario.getId(), pin);
    }

    // ---------- Ayudantes ----------

    /**
     * Un PIN débil es fácil de adivinar: todos los dígitos iguales (111111) o seguidos
     * (123456, 654321). Se rechaza al registrarse y al cambiar el PIN.
     * (Los PIN de demostración de la carga inicial no pasan por aquí.)
     */
    static boolean esPinDebil(String pin) {
        boolean iguales = true, subiendo = true, bajando = true;
        for (int i = 1; i < pin.length(); i++) {
            int anterior = pin.charAt(i - 1), actual = pin.charAt(i);
            if (actual != anterior) iguales = false;
            if (actual != anterior + 1) subiendo = false;
            if (actual != anterior - 1) bajando = false;
        }
        return iguales || subiendo || bajando;
    }

    private static void exigirPinSeguro(String pin) {
        if (esPinDebil(pin)) {
            throw new DatosInvalidosException("PIN_DEBIL", "El PIN es muy fácil de adivinar (dígitos iguales o seguidos).");
        }
    }

    /** Lanza 403 si el perfil de quien llama no está entre los permitidos. */
    static void exigirPerfil(Usuario usuario, Perfil... permitidos) {
        for (Perfil perfil : permitidos) {
            if (usuario.getPerfil() == perfil) return;
        }
        throw new SinPermisoException("SIN_PERMISO", "Tu perfil no permite esta acción.");
    }

    private Usuario buscar(String id) {
        return usuarios.findById(SesionServicio.normalizarId(id))
                .orElseThrow(() -> new NoEncontradoException("NO_ENCONTRADO", "No existe ese usuario."));
    }

    /** Las cuentas de Administrador no se modifican desde la API: evita quedar sin administrador. */
    private Usuario buscarModificable(String id) {
        Usuario usuario = buscar(id);
        if (usuario.getPerfil() == Perfil.ADMINISTRADOR) {
            throw new ConflictoException("USUARIO_PROTEGIDO", "Las cuentas de Administrador no se modifican.");
        }
        return usuario;
    }

    /** Siguiente número del prefijo: si existen OP-001 y OP-002, devuelve OP-003. */
    private String siguienteId(Perfil perfil) {
        String prefijo = perfil.getPrefijoId() + "-";
        int mayor = usuarios.findByIdStartingWith(prefijo).stream()
                .map(u -> u.getId().substring(prefijo.length()))
                .filter(n -> n.matches("\\d+"))
                .mapToInt(Integer::parseInt)
                .max().orElse(0);
        return String.format(Locale.ROOT, "%s%03d", prefijo, mayor + 1);
    }

    private static List<String> limpiar(List<String> ids) {
        if (ids == null) return List.of();
        return ids.stream().map(s -> s.trim().toUpperCase(Locale.ROOT)).distinct().toList();
    }

    /**
     * Revisa el formato y el tipo (T = tienda, B = bodega) de cada ubicación.
     * Si la cuenta queda ACTIVA, la lista no puede estar vacía.
     */
    private static void validarUbicaciones(List<String> ids, char tipo, EstadoUsuario estado) {
        if (estado == EstadoUsuario.ACTIVO && ids.isEmpty()) {
            throw new DatosInvalidosException("UBICACIONES_OBLIGATORIAS", "Asigna al menos una ubicación.");
        }
        for (String id : ids) {
            if (!ID_UBICACION.matcher(id).matches() || id.charAt(0) != tipo) {
                throw new DatosInvalidosException("UBICACION_INVALIDA", "La ubicación " + id + " no corresponde a este perfil.");
            }
        }
    }
}
