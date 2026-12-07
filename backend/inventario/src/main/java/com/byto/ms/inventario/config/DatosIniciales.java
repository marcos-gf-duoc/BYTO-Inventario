package com.byto.ms.inventario.config;

import com.byto.ms.inventario.modelo.Alerta;
import com.byto.ms.inventario.modelo.Enums.EstadoAlerta;
import com.byto.ms.inventario.modelo.Enums.EstadoStock;
import com.byto.ms.inventario.modelo.Enums.TipoAlerta;
import com.byto.ms.inventario.modelo.Enums.TipoMovimiento;
import com.byto.ms.inventario.modelo.Enums.TipoUbicacion;
import com.byto.ms.inventario.modelo.Existencia;
import com.byto.ms.inventario.modelo.Movimiento;
import com.byto.ms.inventario.modelo.Producto;
import com.byto.ms.inventario.modelo.Ubicacion;
import com.byto.ms.inventario.regla.ReglasStock;
import com.byto.ms.inventario.repositorio.AlertaRepositorio;
import com.byto.ms.inventario.repositorio.ExistenciaRepositorio;
import com.byto.ms.inventario.repositorio.MovimientoRepositorio;
import com.byto.ms.inventario.repositorio.ProductoRepositorio;
import com.byto.ms.inventario.repositorio.UbicacionRepositorio;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Primer arranque: si la base está vacía, la llena con los datos de docs/decisiones_E1.md
 * (los mismos de DatosSinteticos en la app). Después no se vuelve a tocar.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UbicacionRepositorio ubicaciones;
    private final ProductoRepositorio productos;
    private final ExistenciaRepositorio existencias;
    private final MovimientoRepositorio movimientos;
    private final AlertaRepositorio alertas;

    public DatosIniciales(UbicacionRepositorio ubicaciones, ProductoRepositorio productos,
                          ExistenciaRepositorio existencias, MovimientoRepositorio movimientos,
                          AlertaRepositorio alertas) {
        this.ubicaciones = ubicaciones;
        this.productos = productos;
        this.existencias = existencias;
        this.movimientos = movimientos;
        this.alertas = alertas;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (ubicaciones.count() > 0) return;

        // ---------- 13 ubicaciones (Casa Matriz + 3 bodegas + 9 tiendas) ----------
        List<Ubicacion> listaUbicaciones = List.of(
                new Ubicacion("CM", "Casa Matriz BYTO", TipoUbicacion.ADMINISTRATIVA, null, true, 0),
                new Ubicacion("B-ST-1", "Bodega Regional Santiago", TipoUbicacion.BODEGA, "CM", true, 1),
                new Ubicacion("T-ST-1", "BYTO Santiago Centro", TipoUbicacion.TIENDA, "B-ST-1", true, 2),
                new Ubicacion("T-ST-2", "BYTO Santiago Norte", TipoUbicacion.TIENDA, "B-ST-1", true, 3),
                new Ubicacion("T-ST-3", "BYTO Santiago Sur", TipoUbicacion.TIENDA, "B-ST-1", true, 4),
                new Ubicacion("B-LS-1", "Bodega Regional La Serena", TipoUbicacion.BODEGA, "CM", true, 5),
                new Ubicacion("T-LS-1", "BYTO La Serena Centro", TipoUbicacion.TIENDA, "B-LS-1", true, 6),
                new Ubicacion("T-LS-2", "BYTO La Serena Norte", TipoUbicacion.TIENDA, "B-LS-1", true, 7),
                new Ubicacion("T-LS-3", "BYTO La Serena Sur", TipoUbicacion.TIENDA, "B-LS-1", true, 8),
                new Ubicacion("B-CC-1", "Bodega Regional Concepción", TipoUbicacion.BODEGA, "CM", true, 9),
                new Ubicacion("T-CC-1", "BYTO Concepción Centro", TipoUbicacion.TIENDA, "B-CC-1", true, 10),
                new Ubicacion("T-CC-2", "BYTO Concepción Norte", TipoUbicacion.TIENDA, "B-CC-1", true, 11),
                // Inactiva a propósito, para demostrar la administración de tiendas.
                new Ubicacion("T-CC-3", "BYTO Concepción Sur", TipoUbicacion.TIENDA, "B-CC-1", false, 12)
        );
        ubicaciones.saveAll(listaUbicaciones);

        // ---------- 25 productos (5 categorías × 5), EAN-13 ficticios con prefijo 2 ----------
        String[][] catalogo = {
                {"2000000000015", "TE-01", "Audífonos inalámbricos", "Tecnología"},
                {"2000000000022", "TE-02", "Mouse inalámbrico", "Tecnología"},
                {"2000000000039", "TE-03", "Teclado USB", "Tecnología"},
                {"2000000000046", "TE-04", "Parlante Bluetooth portátil", "Tecnología"},
                {"2000000000053", "TE-05", "Cargador USB-C 20 W", "Tecnología"},
                {"2000000000060", "DE-01", "Balón de fútbol N.º 5", "Deportes"},
                {"2000000000077", "DE-02", "Mancuernas 5 kg (par)", "Deportes"},
                {"2000000000084", "DE-03", "Mat de yoga", "Deportes"},
                {"2000000000091", "DE-04", "Botella deportiva 750 ml", "Deportes"},
                {"2000000000107", "DE-05", "Cuerda para saltar", "Deportes"},
                {"2000000000114", "RH-01", "Polera de algodón básica, talla M", "Ropa Hombre"},
                {"2000000000121", "RH-02", "Jeans corte recto, talla M", "Ropa Hombre"},
                {"2000000000138", "RH-03", "Polerón con capucha, talla M", "Ropa Hombre"},
                {"2000000000145", "RH-04", "Camisa manga larga, talla M", "Ropa Hombre"},
                {"2000000000152", "RH-05", "Chaqueta cortaviento, talla M", "Ropa Hombre"},
                {"2000000000169", "RM-01", "Blusa manga corta, talla M", "Ropa Mujer"},
                {"2000000000176", "RM-02", "Jeans tiro alto, talla M", "Ropa Mujer"},
                {"2000000000183", "RM-03", "Vestido casual, talla M", "Ropa Mujer"},
                {"2000000000190", "RM-04", "Polerón cuello redondo, talla M", "Ropa Mujer"},
                {"2000000000206", "RM-05", "Chaqueta acolchada, talla M", "Ropa Mujer"},
                {"2000000000213", "MU-01", "Silla de escritorio", "Muebles"},
                {"2000000000220", "MU-02", "Mesa de centro", "Muebles"},
                {"2000000000237", "MU-03", "Estante de 5 niveles", "Muebles"},
                {"2000000000244", "MU-04", "Velador de 2 cajones", "Muebles"},
                {"2000000000251", "MU-05", "Escritorio 120 cm", "Muebles"},
        };
        List<Producto> listaProductos = new ArrayList<>();
        for (int i = 0; i < catalogo.length; i++) {
            String[] p = catalogo[i];
            listaProductos.add(new Producto(p[0], p[1], p[2], p[3], i));
        }
        productos.saveAll(listaProductos);

        // ---------- Stock: 100 por bodega, 20 por tienda activa, 0 en la inactiva, más excepciones ----------
        Map<String, Integer> excepciones = Map.of(
                "T-ST-1|TE-01", 18, // Normal (tras una entrada)
                "T-ST-1|DE-03", 7,  // Bajo
                "T-ST-1|RH-01", 3,  // Crítico
                "T-ST-1|MU-01", 0,  // Sin stock + reposición declarada
                "T-ST-2|RM-02", 6,  // Bajo producido por un descalce
                "B-ST-1|DE-02", 8,  // Bajo en bodega
                "T-LS-1|TE-04", 20  // Normal (tras una entrada)
        );
        List<Existencia> listaExistencias = new ArrayList<>();
        for (Ubicacion u : listaUbicaciones) {
            if (!u.tieneStock()) continue;
            int general = u.getTipo() == TipoUbicacion.BODEGA ? 100 : (u.isActiva() ? 20 : 0);
            for (Producto p : listaProductos) {
                int stock = excepciones.getOrDefault(u.getId() + "|" + p.getCodigoInterno(), general);
                listaExistencias.add(new Existencia(u.getId(), p.getCodigoInterno(), stock, ReglasStock.STOCK_MINIMO));
            }
        }
        existencias.saveAll(listaExistencias);

        // ---------- 6 movimientos históricos (UTC) ----------
        movimientos.saveAll(List.of(
                mov("MOV-0001", TipoMovimiento.ENTRADA, "T-ST-1", "TE-01", 8, 10, 18, "2026-10-16T13:10:00Z", "OP-001", null, "Recepción semanal"),
                mov("MOV-0002", TipoMovimiento.SALIDA, "T-ST-1", "DE-03", 13, 20, 7, "2026-10-16T18:40:00Z", "OP-001", null, "Ventas del día"),
                mov("MOV-0003", TipoMovimiento.CONTEO, "T-ST-2", "RM-02", 6, 10, 6, "2026-10-17T12:30:00Z", "OP-001", null, "Conteo de sección mujer"),
                mov("MOV-0004", TipoMovimiento.AJUSTE, "T-ST-1", "RH-01", -2, 5, 3, "2026-10-17T15:05:00Z", "OP-001", "Producto dañado", null),
                mov("MOV-0005", TipoMovimiento.SALIDA, "T-ST-1", "MU-01", 4, 4, 0, "2026-10-18T14:20:00Z", "OP-001", null, "Ventas del día"),
                mov("MOV-0006", TipoMovimiento.ENTRADA, "T-LS-1", "TE-04", 12, 8, 20, "2026-10-18T16:00:00Z", "OP-002", null, "Recepción semanal")
        ));

        // ---------- 7 alertas iniciales, todas abiertas ----------
        alertas.saveAll(List.of(
                alerta("ALE-0001", TipoAlerta.STOCK_BAJO, "T-ST-1", "DE-03", "2026-10-16T18:40:00Z", EstadoStock.BAJO, null, "MOV-0002", null),
                alerta("ALE-0002", TipoAlerta.DESCALCE, "T-ST-2", "RM-02", "2026-10-17T12:30:00Z", null, -4, "MOV-0003", null),
                alerta("ALE-0003", TipoAlerta.STOCK_BAJO, "T-ST-2", "RM-02", "2026-10-17T12:30:00Z", EstadoStock.BAJO, null, "MOV-0003", null),
                alerta("ALE-0004", TipoAlerta.STOCK_BAJO, "T-ST-1", "RH-01", "2026-10-17T15:05:00Z", EstadoStock.CRITICO, null, "MOV-0004", null),
                alerta("ALE-0005", TipoAlerta.STOCK_BAJO, "T-ST-1", "MU-01", "2026-10-18T14:20:00Z", EstadoStock.SIN_STOCK, null, "MOV-0005", null),
                alerta("ALE-0006", TipoAlerta.REPOSICION, "T-ST-1", "MU-01", "2026-10-18T17:00:00Z", null, null, null, "EB-001"),
                // Carga inicial: no la originó ningún movimiento.
                alerta("ALE-0007", TipoAlerta.STOCK_BAJO, "B-ST-1", "DE-02", "2026-10-16T12:00:00Z", EstadoStock.BAJO, null, null, null)
        ));
    }

    private static Movimiento mov(String id, TipoMovimiento tipo, String ubicacion, String codigo, int cantidad,
                                  int antes, int despues, String fecha, String operador, String motivo, String observacion) {
        return new Movimiento(id, tipo, ubicacion, codigo, cantidad, antes, despues, Instant.parse(fecha),
                operador, motivo, observacion);
    }

    private static Alerta alerta(String id, TipoAlerta tipo, String ubicacion, String codigo, String fecha,
                                 EstadoStock nivel, Integer diferencia, String movimiento, String declaradaPor) {
        return new Alerta(id, tipo, ubicacion, codigo, EstadoAlerta.ABIERTA, Instant.parse(fecha),
                nivel, diferencia, movimiento, declaradaPor, null);
    }
}
