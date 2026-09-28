package com.defensa.gestion_militar.DTOs.Response;

public record CuerpoResponseDTO(
        Long id,
        String denominacionCuerpo) {

    public CuerpoResponseDTO() {
        this(null, null);
    }
}