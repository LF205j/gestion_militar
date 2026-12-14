package com.defensa.gestion_militar.DTOs.Request;

import java.util.Set;

public record RolRequestDTO(
        String nombre,
        Integer nivelJerarquia,
        Set<Long> idsPermisos) {
}
