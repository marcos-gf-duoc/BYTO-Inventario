package com.byto.ms.usuarios.modelo;

/**
 * Los 4 roles de BYTO (docs/decisiones_ET.md, "Roles y privilegios").
 * El prefijo forma el ID anonimizado de cada usuario: OP-001, EB-001, GE-001, AD-001.
 */
public enum Perfil {
    OPERADOR("OP"),
    ENCARGADO_BODEGA("EB"),
    GERENTE("GE"),
    ADMINISTRADOR("AD");

    private final String prefijoId;

    Perfil(String prefijoId) {
        this.prefijoId = prefijoId;
    }

    public String getPrefijoId() {
        return prefijoId;
    }
}
