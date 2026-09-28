package com.defensa.gestion_militar.Enum;

import lombok.Getter;

@Getter
public enum Recurso {
    CUARTEL("Cuartel", "cuartel"),
    CUERPO("Cuerpo", "cuerpo"),
    COMPANIA("Compañía", "compania"),
    SERVICIO("Servicio", "servicio"),
    USUARIO("Usuarios", "usuario"),
    ROL("Roles", "rol");

    private final String titulo;
    private final String slug;

    Recurso(String titulo, String slug) {
        this.titulo = titulo;
        this.slug = slug;
    }
}
