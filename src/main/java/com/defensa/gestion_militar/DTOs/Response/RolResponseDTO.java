package com.defensa.gestion_militar.DTOs.Response;

import java.util.List;

public record RolResponseDTO(
        Long id,
        String nombre,
        Integer nivelJerarquia,
        List<String> nombresPermisos,
        Boolean estado) {
    public RolResponseDTO() {
        this(null, null, null, List.of(), true);
    }
}
