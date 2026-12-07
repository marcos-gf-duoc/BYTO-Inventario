package com.byto.ms.inventario.servicio;

import com.byto.ms.inventario.dto.Respuestas.ExistenciaDetalle;
import com.byto.ms.inventario.dto.Respuestas.ExistenciaDto;
import com.byto.ms.inventario.dto.Respuestas.ResumenUbicacion;
import com.byto.ms.inventario.dto.Respuestas.Tablero;
import com.byto.ms.inventario.excepcion.ConflictoException;
import com.byto.ms.inventario.excepcion.NoEncontradoException;
import com.byto.ms.inventario.modelo.Alerta;
import com.byto.ms.inventario.modelo.Enums.EstadoAlerta;
import com.byto.ms.inventario.modelo.Enums.EstadoStock;
import com.byto.ms.inventario.modelo.Enums.Perfil;
import com.byto.ms.inventario.modelo.Existencia;
import com.byto.ms.inventario.modelo.ExistenciaId;
import com.byto.ms.inventario.modelo.Producto;
import com.byto.ms.inventario.modelo.Ubicacion;
import com.byto.ms.inventario.regla.ReglasStock;
import com.byto.ms.inventario.repositorio.AlertaRepositorio;
import com.byto.ms.inventario.repositorio.ExistenciaRepositorio;
import com.byto.ms.inventario.repositorio.ProductoRepositorio;
import com.byto.ms.inventario.repositorio.UbicacionRepositorio;
import com.byto.ms.inventario.seguridad.Permisos;
import com.byto.ms.inventario.seguridad.UsuarioSesion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Ubicaciones, catálogo, existencias y tablero (endpoints 2 a 6 y 12). */
@Service
public class InventarioServicio {

    private final UbicacionRepositorio ubicaciones;
    private final ProductoRepositorio productos;
    private final ExistenciaRepositorio existencias;
    private final AlertaRepositorio alertas;

    public InventarioServicio(UbicacionRepositorio ubicaciones, ProductoRepositorio productos,
                              ExistenciaRepositorio existencias, AlertaRepositorio alertas) {
        this.ubicaciones = ubicaciones;
        this.productos = productos;
        this.existencias = existencias;
        this.alertas = alertas;
    }

    // ---------- 2 y 3. Ubicaciones ----------

    /** Gerente y Administrador: todas. Operador y Encargado: las de trabajo y las de consulta. */
    public List<Ubicacion> ubicacionesDe(UsuarioSesion usuario) {
        List<Ubicacion> todas = ubicaciones.findAllByOrderByOrdenAsc();
        if (usuario.perfil() == Perfil.GERENTE || usuario.perfil() == Perfil.ADMINISTRADOR) {
            return todas;
        }
        var propias = Permisos.ubicacionesPropias(usuario);
        return todas.stream().filter(u -> propias.contains(u.getId())).toList();
    }

    /** Activar o desactivar una tienda o bodega: solo el Administrador (gestiona el sistema). */
    @Transactional
    public Ubicacion cambiarEstado(UsuarioSesion usuario, String ubicacionId, boolean activa) {
        Permisos.exigirPerfil(usuario, Perfil.ADMINISTRADOR);
        Ubicacion ubicacion = buscarUbicacion(ubicacionId);
        if (!ubicacion.tieneStock()) {
            throw new ConflictoException("UBICACION_SIN_STOCK", ubicacion.getNombre() + " no se puede desactivar.");
        }
        ubicacion.setActiva(activa);
        return ubicaciones.save(ubicacion);
    }

    // ---------- 4, 5 y 6. Existencias y productos ----------

    /**
     * Inventario de una ubicación, en el orden del catálogo.
     * @param busqueda texto en nombre, código interno o EAN (sin distinguir mayúsculas ni tildes).
     * @param estado filtro por estado del stock; null = todos.
     */
    public List<ExistenciaDetalle> existencias(UsuarioSesion usuario, String ubicacionId, String busqueda, EstadoStock estado) {
        buscarUbicacion(ubicacionId);
        Permisos.exigir(Permisos.puedeConsultar(usuario, ubicacionId));
        Map<String, Producto> catalogo = catalogoPorCodigo();
        String texto = normalizar(busqueda == null ? "" : busqueda);
        return existencias.findByUbicacionId(ubicacionId).stream()
                .map(e -> detalle(e, catalogo))
                .filter(d -> estado == null || d.estado() == estado)
                .filter(d -> texto.isEmpty() || coincide(d.producto(), texto))
                .sorted(Comparator.comparingInt(d -> d.producto().getOrden()))
                .toList();
    }

    public ExistenciaDetalle existencia(UsuarioSesion usuario, String ubicacionId, String codigoInterno) {
        Permisos.exigir(Permisos.puedeConsultar(usuario, ubicacionId));
        Existencia existencia = buscarExistencia(ubicacionId, codigoInterno);
        return detalle(existencia, catalogoPorCodigo());
    }

    public List<Producto> catalogo() {
        return productos.findAllByOrderByOrdenAsc();
    }

    public Producto productoPorEan(String ean) {
        return productos.findByEan13(ean.trim())
                .orElseThrow(() -> new NoEncontradoException("NO_ENCONTRADO", "No hay un producto con ese código."));
    }

    // ---------- 12. Tablero ----------

    /** Totales por ubicación y alertas abiertas: solo el Gerente. */
    public Tablero tablero(UsuarioSesion usuario) {
        Permisos.exigirPerfil(usuario, Perfil.GERENTE);
        List<Alerta> abiertas = alertas.filtrar(null, null, EstadoAlerta.ABIERTA);
        Map<String, List<Existencia>> porUbicacion = existencias.findAll().stream()
                .collect(Collectors.groupingBy(Existencia::getUbicacionId));
        List<ResumenUbicacion> resumenes = ubicaciones.findAllByOrderByOrdenAsc().stream()
                .filter(Ubicacion::tieneStock)
                .map(u -> {
                    List<Existencia> propias = porUbicacion.getOrDefault(u.getId(), List.of());
                    Map<EstadoStock, Long> conteo = propias.stream()
                            .collect(Collectors.groupingBy(e -> ReglasStock.estadoDe(e.getStock()), Collectors.counting()));
                    return new ResumenUbicacion(u,
                            propias.stream().mapToInt(Existencia::getStock).sum(),
                            conteo.getOrDefault(EstadoStock.NORMAL, 0L).intValue(),
                            conteo.getOrDefault(EstadoStock.BAJO, 0L).intValue(),
                            conteo.getOrDefault(EstadoStock.CRITICO, 0L).intValue(),
                            conteo.getOrDefault(EstadoStock.SIN_STOCK, 0L).intValue(),
                            (int) abiertas.stream().filter(a -> a.getUbicacionId().equals(u.getId())).count());
                })
                .toList();
        return new Tablero(resumenes, abiertas.size());
    }

    // ---------- Ayudantes (también los usan los otros servicios) ----------

    public Ubicacion buscarUbicacion(String ubicacionId) {
        return ubicaciones.findById(ubicacionId)
                .orElseThrow(() -> new NoEncontradoException("NO_ENCONTRADO", "No existe la ubicación " + ubicacionId + "."));
    }

    public Existencia buscarExistencia(String ubicacionId, String codigoInterno) {
        return existencias.findById(new ExistenciaId(ubicacionId, codigoInterno))
                .orElseThrow(() -> new NoEncontradoException("NO_ENCONTRADO", "No hay " + codigoInterno + " en " + ubicacionId + "."));
    }

    public Map<String, Producto> catalogoPorCodigo() {
        return productos.findAll().stream().collect(Collectors.toMap(Producto::getCodigoInterno, Function.identity()));
    }

    private static ExistenciaDetalle detalle(Existencia e, Map<String, Producto> catalogo) {
        return new ExistenciaDetalle(ExistenciaDto.desde(e), catalogo.get(e.getCodigoInterno()), ReglasStock.estadoDe(e.getStock()));
    }

    /** "Cajón" y "cajon" coinciden: minúsculas y sin tildes (como domain/BusquedaTexto de la app). */
    static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{Mn}+", "")
                .toLowerCase(Locale.ROOT).trim();
    }

    private static boolean coincide(Producto p, String texto) {
        return normalizar(p.getNombre()).contains(texto)
                || normalizar(p.getCodigoInterno()).contains(texto)
                || p.getEan13().contains(texto);
    }
}
