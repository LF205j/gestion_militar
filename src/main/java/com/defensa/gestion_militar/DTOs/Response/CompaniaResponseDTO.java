package com.defensa.gestion_militar.DTOs.Response;

public record CompaniaResponseDTO(
        Long id,
        String actividadPrincipal) {

    public CompaniaResponseDTO() {
        this(null, null);
    }
}