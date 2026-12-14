package com.defensa.gestion_militar.DTOs.Request;

import com.defensa.gestion_militar.Enum.NivelJerarquia;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ServiciosRequestDTO(
        @NotBlank(message = "El nombre del servicio es obligatorio.") @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.") String nombreServicio,

        @NotBlank(message = "La descripción del servicio es obligatoria.") @Size(max = 255, message = "La descripción no puede superar los 255 caracteres.") String descripcionServicio,

        @NotNull(message = "El rango es obligatorio.") @Min(value = NivelJerarquia.NIVEL_MIN, message = "El rango mínimo permitido es "
                + NivelJerarquia.NIVEL_MIN
                + ".") @Max(value = NivelJerarquia.NIVEL_MAX, message = "El rango máximo permitido es "
                        + NivelJerarquia.NIVEL_MAX + ".") Integer rango) {

    public ServiciosRequestDTO() {
        this(null, null, null);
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
