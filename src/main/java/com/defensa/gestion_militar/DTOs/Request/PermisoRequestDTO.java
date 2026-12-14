package com.defensa.gestion_militar.DTOs.Request;

import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;

public record PermisoRequestDTO(
        String nombre,
        Recurso recurso,
        Accion accion) {
}
