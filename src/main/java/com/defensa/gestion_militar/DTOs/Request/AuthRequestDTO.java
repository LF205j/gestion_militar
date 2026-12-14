package com.defensa.gestion_militar.DTOs.Request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AuthRequestDTO(
        @NotBlank(message = "El email es obligatorio.") @Email(message = "Debe ingresar un email válido.") String email,
        @NotBlank(message = "La contraseña es obligatoria.") String contrasenia) {
}