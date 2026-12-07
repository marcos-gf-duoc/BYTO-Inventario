package com.byto.ms.inventario.modelo;

/**
 * Enumeraciones del dominio, con los mismos nombres que en la app (data/model/Enums.kt):
 * viajan así en el JSON. Java exige un archivo por tipo público, por eso van anidadas.
 */
public final class Enums {

    private Enums() {
    }

    /** Solo TIENDA y BODEGA tienen stock; ADMINISTRATIVA es la Casa Matriz. */
    public enum TipoUbicacion { TIENDA, BODEGA, ADMINISTRATIVA }

    /** Mismos perfiles que el microservicio de usuarios. */
    public enum Perfil { OPERADOR, ENCARGADO_BODEGA, GERENTE, ADMINISTRADOR }

    public enum TipoMovimiento { ENTRADA, SALIDA, AJUSTE, CONTEO }

    /** NORMAL ≥ 10, BAJO 5–9, CRITICO 1–4, SIN_STOCK = 0. */
    public enum EstadoStock { NORMAL, BAJO, CRITICO, SIN_STOCK }

    public enum TipoAlerta { STOCK_BAJO, DESCALCE, REPOSICION }

    public enum EstadoAlerta { ABIERTA, REVISADA, CERRADA }
}
