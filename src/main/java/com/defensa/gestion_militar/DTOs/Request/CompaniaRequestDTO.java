package com.defensa.gestion_militar.DTOs.Request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CompaniaRequestDTO(
        @NotBlank(message = "La actividad principal de la compañía es obligatoria.") @Size(max = 100, message = "La actividad principal no puede superar los 100 caracteres.") String actividadPrincipal,

        Long cuartelId) {

    public CompaniaRequestDTO(String actividadPrincipal) {
        this(actividadPrincipal, null);
    }

    public CompaniaRequestDTO() {
        this(null, null);
    }
}
