package com.defensa.gestion_militar.DTOs.Request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CuerpoRequestDTO(
        @NotBlank(message = "La denominación del cuerpo es obligatoria.") @Size(max = 100, message = "La denominación no puede superar los 100 caracteres.") String denominacionCuerpo) {

    public CuerpoRequestDTO() {
        this(null);
    }
}
