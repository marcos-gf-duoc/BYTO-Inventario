package com.byto.ms.inventario.modelo;

import java.io.Serializable;

/** Clave compuesta de Existencia. JPA exige que sea Serializable y tenga equals/hashCode (el record los trae). */
public record ExistenciaId(String ubicacionId, String codigoInterno) implements Serializable {

    /** JPA necesita un constructor sin parámetros también en la clave. */
    public ExistenciaId() {
        this(null, null);
    }
}
