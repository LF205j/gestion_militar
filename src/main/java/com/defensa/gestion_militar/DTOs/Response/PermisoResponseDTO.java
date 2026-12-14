package com.defensa.gestion_militar.DTOs.Response;

public record PermisoResponseDTO(
        Long id,
        String nombre,
        String recurso,
        String accion) {
    public PermisoResponseDTO() {
        this(null, null, null, null);
    }
}
