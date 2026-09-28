package com.defensa.gestion_militar.DTOs.Request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CuartelRequestDTO(
        @NotBlank(message = "El nombre del cuartel es obligatorio.") @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.") String nombreCuartel,

        @NotBlank(message = "La ubicación del cuartel es obligatoria.") @Size(max = 100, message = "La ubicación no puede superar los 100 caracteres.") String ubicacion) {

    public CuartelRequestDTO() {
        this(null, null);
    }
}
