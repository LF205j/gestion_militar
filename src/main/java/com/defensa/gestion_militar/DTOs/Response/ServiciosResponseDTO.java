package com.defensa.gestion_militar.DTOs.Response;

import com.defensa.gestion_militar.Enum.NivelJerarquia;

public record ServiciosResponseDTO(
        Long id,
        String nombreServicio,
        String descripcionServicio,
        Integer rango,
        String descripcionRango,
        Boolean estado) {

    public ServiciosResponseDTO {
        if (descripcionRango == null || descripcionRango.isBlank()) {
            descripcionRango = NivelJerarquia.descripcionServicioPorNivel(rango);
        }
    }

    public ServiciosResponseDTO(Long id, String nombreServicio, String descripcionServicio, Integer rango, Boolean estado) {
        this(
                id,
                nombreServicio,
                descripcionServicio,
                rango,
                NivelJerarquia.descripcionServicioPorNivel(rango),
                estado);
    }


    public ServiciosResponseDTO() {
        this(null, null, null, null, null, true);
    }

    public String nombre_servicio() {
        return nombreServicio;
    }

    public String getNombre_servicio() {
        return nombreServicio;
    }

    public String descripcion_servicio() {
        return descripcionServicio;
    }

    public String getDescripcion_servicio() {
        return descripcionServicio;
    }
}
