package com.defensa.gestion_militar.DTOs.Response;

public record CuartelResponseDTO(
        Long id,
        String nombreCuartel,
        String ubicacion,
        Integer cantidadCompanias,
        Boolean estado) {
    public CuartelResponseDTO() {
        this(null, null, null, 0, true);
    }
}
