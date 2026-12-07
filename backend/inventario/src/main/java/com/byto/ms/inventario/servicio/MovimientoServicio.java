package com.byto.ms.inventario.servicio;

import com.byto.ms.inventario.dto.Respuestas.ResultadoMovimiento;
import com.byto.ms.inventario.dto.Solicitudes.NuevoMovimiento;
import com.byto.ms.inventario.excepcion.ConflictoException;
import com.byto.ms.inventario.excepcion.DatosInvalidosException;
import com.byto.ms.inventario.modelo.Alerta;
import com.byto.ms.inventario.modelo.Enums.EstadoAlerta;
import com.byto.ms.inventario.modelo.Enums.EstadoStock;
import com.byto.ms.inventario.modelo.Enums.Perfil;
import com.byto.ms.inventario.modelo.Enums.TipoAlerta;
import com.byto.ms.inventario.modelo.Enums.TipoMovimiento;
import com.byto.ms.inventario.modelo.Existencia;
import com.byto.ms.inventario.modelo.Movimiento;
import com.byto.ms.inventario.modelo.Ubicacion;
import com.byto.ms.inventario.regla.ReglaMovimiento;
import com.byto.ms.inventario.regla.ReglasStock;
import com.byto.ms.inventario.repositorio.AlertaRepositorio;
import com.byto.ms.inventario.repositorio.ExistenciaRepositorio;
import com.byto.ms.inventario.repositorio.MovimientoRepositorio;
import com.byto.ms.inventario.seguridad.Permisos;
import com.byto.ms.inventario.seguridad.UsuarioSesion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Registrar movimientos (endpoint 7) e historial de auditoría (endpoint 8). */
@Service
public class MovimientoServicio {

    private final InventarioServicio inventario;
    private final ExistenciaRepositorio existencias;
    private final MovimientoRepositorio movimientos;
    private final AlertaRepositorio alertas;
    private final Clock reloj;

    public MovimientoServicio(InventarioServicio inventario, ExistenciaRepositorio existencias,
                              MovimientoRepositorio movimientos, AlertaRepositorio alertas, Clock reloj) {
        this.inventario = inventario;
        this.existencias = existencias;
        this.movimientos = movimientos;
        this.alertas = alertas;
        this.reloj = reloj;
    }

    /**
     * Registra un movimiento y actualiza las alertas, todo en una transacción: si algo falla,
     * no queda nada a medias (ni el stock cambiado sin su movimiento).
     *
     * synchronized: un movimiento a la vez, para que dos operadores no reciban el mismo ID
     * ni lean el mismo stock antes de que el otro lo cambie.
     */
    @Transactional
    public synchronized ResultadoMovimiento registrar(UsuarioSesion operador, NuevoMovimiento datos) {
        Ubicacion ubicacion = inventario.buscarUbicacion(datos.ubicacionId());
        Permisos.exigir(Permisos.puedeRegistrarEn(operador, ubicacion));
        if (!ubicacion.isActiva()) {
            throw new ConflictoException("UBICACION_INACTIVA", ubicacion.getNombre() + " está deshabilitada.");
        }
        Existencia existencia = inventario.buscarExistencia(datos.ubicacionId(), datos.codigoInterno());
        int stockAntes = existencia.getStock();

        // Polimorfismo: cada tipo de movimiento valida y calcula a su manera.
        ReglaMovimiento regla = ReglaMovimiento.para(datos.tipo());
        String error = regla.validar(stockAntes, datos.cantidad(), datos.motivo(), datos.observacion());
        if (error != null) {
            // 409 si choca con el stock; 400 si el dato está mal escrito.
            boolean conflicto = error.equals("STOCK_INSUFICIENTE") || error.equals("STOCK_NEGATIVO");
            String mensaje = "Movimiento inválido: " + error + " (stock actual " + stockAntes + ", cantidad " + datos.cantidad() + ").";
            throw conflicto ? new ConflictoException(error, mensaje) : new DatosInvalidosException(error, mensaje);
        }
        int stockDespues = regla.stockResultante(stockAntes, datos.cantidad());
        existencia.setStock(stockDespues);
        existencias.save(existencia);

        Movimiento movimiento = movimientos.save(new Movimiento(
                siguienteId("MOV", movimientos.count()), datos.tipo(), datos.ubicacionId(), datos.codigoInterno(),
                datos.cantidad(), stockAntes, stockDespues, reloj.instant(), operador.id(),
                vacioANulo(datos.tipo() == TipoMovimiento.AJUSTE ? datos.motivo() : null), vacioANulo(datos.observacion())));

        // Primero el descalce y luego el stock bajo, como en el ejemplo de la API.
        List<Alerta> generadas = new ArrayList<>();
        if (datos.tipo() == TipoMovimiento.CONTEO && stockDespues != stockAntes) {
            generadas.add(abrirDescalce(movimiento));
        }
        Alerta stockBajo = actualizarAlertaStockBajo(movimiento);
        if (stockBajo != null) generadas.add(stockBajo);
        if (datos.tipo() == TipoMovimiento.ENTRADA) {
            cerrarReposicion(datos.ubicacionId(), datos.codigoInterno());
        }
        return new ResultadoMovimiento(movimiento, generadas);
    }

    /**
     * Historial según quién pregunta (docs/decisiones_E1.md, "P13"):
     * Gerente todo; Encargado sus ubicaciones; Operador solo lo suyo; Administrador nada.
     */
    public List<Movimiento> historial(UsuarioSesion usuario, String ubicacionId, String operadorId,
                                      TipoMovimiento tipo, Instant desde, Instant hasta) {
        Permisos.exigir(usuario.perfil() != Perfil.ADMINISTRADOR);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new DatosInvalidosException("RANGO_FECHAS_INVALIDO", "\"Desde\" no puede ser posterior a \"Hasta\".");
        }
        if (ubicacionId != null) {
            Permisos.exigir(Permisos.puedeConsultar(usuario, ubicacionId));
        }
        // El Operador ve solo sus movimientos, aunque pida los de otro.
        String operador = usuario.perfil() == Perfil.OPERADOR ? usuario.id() : operadorId;
        var propias = Permisos.ubicacionesPropias(usuario);
        return movimientos.filtrar(ubicacionId, operador, tipo, desde, hasta).stream()
                .filter(m -> Permisos.veTodas(usuario) || propias.contains(m.getUbicacionId()))
                .toList();
    }

    // ---------- Alertas automáticas ----------

    private Alerta abrirDescalce(Movimiento m) {
        return alertas.save(new Alerta(siguienteId("ALE", alertas.count()), TipoAlerta.DESCALCE, m.getUbicacionId(),
                m.getCodigoInterno(), EstadoAlerta.ABIERTA, m.getFechaUtc(), null,
                m.getStockDespues() - m.getStockAntes(), m.getId(), null, null));
    }

    /**
     * Una sola alerta de stock bajo abierta por producto y ubicación:
     * stock < 10 sin alerta → la abre (es "generada"); con alerta → actualiza su nivel;
     * stock ≥ 10 con alerta → la cierra.
     */
    private Alerta actualizarAlertaStockBajo(Movimiento m) {
        EstadoStock nivel = ReglasStock.estadoDe(m.getStockDespues());
        var abierta = alertas.findFirstByTipoAndEstadoAndUbicacionIdAndCodigoInterno(
                TipoAlerta.STOCK_BAJO, EstadoAlerta.ABIERTA, m.getUbicacionId(), m.getCodigoInterno());
        if (nivel == EstadoStock.NORMAL) {
            abierta.ifPresent(a -> {
                a.setEstado(EstadoAlerta.CERRADA);
                alertas.save(a);
            });
            return null;
        }
        if (abierta.isPresent()) {
            Alerta a = abierta.get();
            if (a.getNivel() != nivel) {
                a.setNivel(nivel);
                alertas.save(a);
            }
            return null;
        }
        return alertas.save(new Alerta(siguienteId("ALE", alertas.count()), TipoAlerta.STOCK_BAJO, m.getUbicacionId(),
                m.getCodigoInterno(), EstadoAlerta.ABIERTA, m.getFechaUtc(), nivel, null, m.getId(), null, null));
    }

    /** Una entrada en la tienda cumple la reposición pendiente de ese producto. */
    private void cerrarReposicion(String ubicacionId, String codigoInterno) {
        alertas.findFirstByTipoAndEstadoAndUbicacionIdAndCodigoInterno(
                TipoAlerta.REPOSICION, EstadoAlerta.ABIERTA, ubicacionId, codigoInterno).ifPresent(a -> {
            a.setEstado(EstadoAlerta.CERRADA);
            alertas.save(a);
        });
    }

    /** "MOV" con 6 existentes → "MOV-0007". */
    static String siguienteId(String prefijo, long cantidadActual) {
        return String.format(Locale.ROOT, "%s-%04d", prefijo, cantidadActual + 1);
    }

    private static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
