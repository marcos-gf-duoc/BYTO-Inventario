package com.byto.ms.inventario.servicio;

import com.byto.ms.inventario.excepcion.ConflictoException;
import com.byto.ms.inventario.excepcion.DatosInvalidosException;
import com.byto.ms.inventario.excepcion.NoEncontradoException;
import com.byto.ms.inventario.modelo.Alerta;
import com.byto.ms.inventario.modelo.Enums.EstadoAlerta;
import com.byto.ms.inventario.modelo.Enums.Perfil;
import com.byto.ms.inventario.modelo.Enums.TipoAlerta;
import com.byto.ms.inventario.modelo.Enums.TipoUbicacion;
import com.byto.ms.inventario.modelo.Ubicacion;
import com.byto.ms.inventario.repositorio.AlertaRepositorio;
import com.byto.ms.inventario.seguridad.Permisos;
import com.byto.ms.inventario.seguridad.UsuarioSesion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/** Consulta de alertas, reposiciones y revisión de descalces (endpoints 9, 10 y 11). */
@Service
public class AlertaServicio {

    private final InventarioServicio inventario;
    private final AlertaRepositorio alertas;
    private final Clock reloj;

    public AlertaServicio(InventarioServicio inventario, AlertaRepositorio alertas, Clock reloj) {
        this.inventario = inventario;
        this.alertas = alertas;
        this.reloj = reloj;
    }

    /** Solo las de las ubicaciones del usuario (el Gerente ve todas; el Administrador, ninguna). */
    public List<Alerta> listar(UsuarioSesion usuario, String ubicacionId, TipoAlerta tipo, EstadoAlerta estado) {
        Permisos.exigir(usuario.perfil() != Perfil.ADMINISTRADOR);
        if (ubicacionId != null) {
            Permisos.exigir(Permisos.puedeConsultar(usuario, ubicacionId));
        }
        return alertas.filtrar(ubicacionId, tipo, estado).stream()
                .filter(a -> Permisos.puedeConsultar(usuario, a.getUbicacionId()))
                .toList();
    }

    /**
     * El Encargado declara una reposición en una tienda que abastece. Una sola abierta por
     * producto y tienda: si hubiera dos, una entrada cerraría solo una.
     */
    @Transactional
    public synchronized Alerta declararReposicion(UsuarioSesion encargado, String ubicacionId,
                                                  String codigoInterno, String observacion) {
        Ubicacion ubicacion = inventario.buscarUbicacion(ubicacionId);
        if (ubicacion.getTipo() != TipoUbicacion.TIENDA) {
            throw new DatosInvalidosException("UBICACION_NO_ES_TIENDA", "La reposición solo se declara para tiendas.");
        }
        Permisos.exigir(Permisos.puedeDeclararReposicionEn(encargado, ubicacionId));
        if (!ubicacion.isActiva()) {
            throw new ConflictoException("UBICACION_INACTIVA", ubicacion.getNombre() + " está deshabilitada.");
        }
        inventario.buscarExistencia(ubicacionId, codigoInterno);
        boolean yaAbierta = alertas.findFirstByTipoAndEstadoAndUbicacionIdAndCodigoInterno(
                TipoAlerta.REPOSICION, EstadoAlerta.ABIERTA, ubicacionId, codigoInterno).isPresent();
        if (yaAbierta) {
            throw new ConflictoException("REPOSICION_YA_ABIERTA",
                    "Ya hay una reposición abierta de " + codigoInterno + " en " + ubicacionId + ".");
        }
        String nota = observacion == null || observacion.isBlank() ? null : observacion.trim();
        return alertas.save(new Alerta(MovimientoServicio.siguienteId("ALE", alertas.count()), TipoAlerta.REPOSICION,
                ubicacionId, codigoInterno, EstadoAlerta.ABIERTA, reloj.instant(), null, null, null,
                encargado.id(), nota));
    }

    /** Marca un descalce abierto como revisado: Encargado (sus ubicaciones) o Gerente. */
    @Transactional
    public Alerta marcarRevisado(UsuarioSesion usuario, String alertaId, EstadoAlerta nuevoEstado) {
        if (nuevoEstado != EstadoAlerta.REVISADA) {
            throw new DatosInvalidosException("ESTADO_INVALIDO", "Solo se puede marcar como REVISADA.");
        }
        Alerta alerta = alertas.findById(alertaId)
                .orElseThrow(() -> new NoEncontradoException("NO_ENCONTRADO", "No existe la alerta " + alertaId + "."));
        Permisos.exigir(Permisos.puedeRevisarDescalceEn(usuario, alerta.getUbicacionId()));
        if (alerta.getTipo() != TipoAlerta.DESCALCE || alerta.getEstado() != EstadoAlerta.ABIERTA) {
            throw new ConflictoException("ALERTA_NO_REVISABLE", "Solo se puede revisar un descalce abierto.");
        }
        alerta.setEstado(EstadoAlerta.REVISADA);
        return alertas.save(alerta);
    }
}
