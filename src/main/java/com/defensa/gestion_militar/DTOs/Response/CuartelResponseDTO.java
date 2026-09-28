package com.defensa.gestion_militar.DTOs.Response;

public record CuartelResponseDTO(
        Long id,
        String nombreCuartel,
        String ubicacion,
        Integer cantidadCompanias) {
    // Constructor auxiliar si no se calcula la cantidad de compañías
    public CuartelResponseDTO(Long id, String nombreCuartel, String ubicacion) {
        this(id, nombreCuartel, ubicacion, 0);
    }

    public CuartelResponseDTO() {
        this(null, null, null, 0);
    }
}
