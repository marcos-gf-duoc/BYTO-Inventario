package com.byto.ms.inventario.regla;

import com.byto.ms.inventario.modelo.Enums.EstadoStock;

/** Umbrales globales de stock (docs/decisiones_E1.md), iguales a domain/ReglasInventario de la app. */
public final class ReglasStock {

    public static final int UMBRAL_NORMAL = 10;
    public static final int UMBRAL_BAJO = 5;
    public static final int STOCK_MINIMO = 10;
    public static final int MAX_CARACTERES_OBSERVACION = 200;

    private ReglasStock() {
    }

    /** Normal ≥ 10, Bajo 5–9, Crítico 1–4, Sin stock 0. */
    public static EstadoStock estadoDe(int stock) {
        if (stock >= UMBRAL_NORMAL) return EstadoStock.NORMAL;
        if (stock >= UMBRAL_BAJO) return EstadoStock.BAJO;
        if (stock >= 1) return EstadoStock.CRITICO;
        return EstadoStock.SIN_STOCK;
    }
}
