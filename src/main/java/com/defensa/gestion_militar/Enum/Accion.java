package com.defensa.gestion_militar.Enum;

import lombok.Getter;

@Getter
public enum Accion {
    CONSULTAR("Consultar", "consultar"),
    CREAR("Agregar", "agregar"),
    MODIFICAR("Editar", "editar"),
    BORRAR("Eliminar", "eliminar");

    private final String label;
    private final String slug;

    Accion(String label, String slug) {
        this.label = label;
        this.slug = slug;
    }
}
