package com.defensa.gestion_militar.DTOs.Response;

public record AuthResponseDTO(
        String token,
        String tipo,
        Long id,
        String email,
        String rol,
        String nombreCompleto) {

    public AuthResponseDTO(String token, Long id, String email, String rol, String nombreCompleto) {
        this(token, "Bearer", id, email, rol, nombreCompleto);
    }
}
