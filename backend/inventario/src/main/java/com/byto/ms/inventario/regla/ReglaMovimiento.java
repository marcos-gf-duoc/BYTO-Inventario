package com.byto.ms.inventario.regla;

import com.byto.ms.inventario.modelo.Enums.TipoMovimiento;

/**
 * Regla de un tipo de movimiento (docs/decisiones_E1.md, "Reglas de movimientos").
 *
 * POO:
 * - Herencia: Entrada, Salida, Ajuste y Conteo extienden esta clase abstracta.
 * - Polimorfismo: el servicio llama a [stockResultante] y [validar] sin saber qué subclase
 *   tiene; cada una responde a su manera. Agregar un tipo nuevo es agregar una subclase,
 *   sin tocar el servicio (en vez de un "when/switch" repetido en varios lugares).
 * - Método plantilla: [validar] fija el orden de las revisiones y llama a los métodos que
 *   cada subclase sobrescribe.
 */
public abstract class ReglaMovimiento {

    /** Stock que queda después del movimiento. */
    public abstract int stockResultante(int stockActual, int cantidad);

    /** ¿La cantidad tiene sentido para este tipo? (entrada > 0, ajuste ≠ 0, etc.). */
    protected abstract boolean cantidadValida(int cantidad);

    /** Revisión propia del tipo; por defecto ninguna. Devuelve el código de error o null. */
    protected String validarPropio(int stockActual, int cantidad, String motivo) {
        return null;
    }

    /**
     * Revisa el movimiento completo. Devuelve null si es válido, o el código del primer error
     * (los mismos códigos que ErrorValidacion de la app).
     */
    public final String validar(int stockActual, int cantidad, String motivo, String observacion) {
        if (!cantidadValida(cantidad)) return "CANTIDAD_INVALIDA";
        String propio = validarPropio(stockActual, cantidad, motivo);
        if (propio != null) return propio;
        if (observacion != null && observacion.length() > ReglasStock.MAX_CARACTERES_OBSERVACION) {
            return "OBSERVACION_MUY_LARGA";
        }
        return null;
    }

    /** Fábrica: entrega la regla que corresponde a cada tipo. */
    public static ReglaMovimiento para(TipoMovimiento tipo) {
        return switch (tipo) {
            case ENTRADA -> new Entrada();
            case SALIDA -> new Salida();
            case AJUSTE -> new Ajuste();
            case CONTEO -> new Conteo();
        };
    }

    // ---------- Subclases ----------

    /** Entrada: suma; cantidad > 0. */
    public static class Entrada extends ReglaMovimiento {
        @Override
        public int stockResultante(int stockActual, int cantidad) {
            return stockActual + cantidad;
        }

        @Override
        protected boolean cantidadValida(int cantidad) {
            return cantidad > 0;
        }
    }

    /** Salida: resta; cantidad > 0 y no mayor que el stock. */
    public static class Salida extends ReglaMovimiento {
        @Override
        public int stockResultante(int stockActual, int cantidad) {
            return stockActual - cantidad;
        }

        @Override
        protected boolean cantidadValida(int cantidad) {
            return cantidad > 0;
        }

        @Override
        protected String validarPropio(int stockActual, int cantidad, String motivo) {
            return cantidad > stockActual ? "STOCK_INSUFICIENTE" : null;
        }
    }

    /** Ajuste: suma o resta según el signo; motivo obligatorio y el resultado no puede ser negativo. */
    public static class Ajuste extends ReglaMovimiento {
        @Override
        public int stockResultante(int stockActual, int cantidad) {
            return stockActual + cantidad;
        }

        @Override
        protected boolean cantidadValida(int cantidad) {
            return cantidad != 0;
        }

        @Override
        protected String validarPropio(int stockActual, int cantidad, String motivo) {
            if (motivo == null || motivo.isBlank()) return "MOTIVO_OBLIGATORIO";
            return stockResultante(stockActual, cantidad) < 0 ? "STOCK_NEGATIVO" : null;
        }
    }

    /** Conteo: lo contado reemplaza al stock del sistema; cantidad ≥ 0. */
    public static class Conteo extends ReglaMovimiento {
        @Override
        public int stockResultante(int stockActual, int cantidad) {
            return cantidad;
        }

        @Override
        protected boolean cantidadValida(int cantidad) {
            return cantidad >= 0;
        }
    }
}
