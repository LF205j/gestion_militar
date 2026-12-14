package com.defensa.gestion_militar.DTOs.Response;

import com.defensa.gestion_militar.Enum.NivelJerarquia;

import java.util.List;

public record RolResponseDTO(
        Long id,
        String nombre,
        Integer nivelJerarquia,
        String descripcionJerarquia,
        List<String> nombresPermisos,
        Boolean esSistema,
        Boolean estado) {

    public RolResponseDTO {
        if (descripcionJerarquia == null || descripcionJerarquia.isBlank()) {
            descripcionJerarquia = NivelJerarquia.etiquetaCortaPorNivel(nivelJerarquia);
        }
        if (esSistema == null) {
            esSistema = false;
        }
    }

    public RolResponseDTO() {
        this(null, null, null, null, List.of(), false, true);
    }
}
