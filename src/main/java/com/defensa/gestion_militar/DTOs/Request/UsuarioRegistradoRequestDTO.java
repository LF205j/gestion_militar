package com.defensa.gestion_militar.DTOs.Request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioRegistradoRequestDTO(
        @NotBlank(message = "El nombre es obligatorio.") @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.") String nombre,

        @NotBlank(message = "El apellido es obligatorio.") @Size(max = 100, message = "El apellido no puede superar los 100 caracteres.") String apellido,

        @NotBlank(message = "El email es obligatorio.") @Email(message = "Debe ingresar un email con formato válido.") @Size(max = 100, message = "El email no puede superar los 100 caracteres.") String email,

        @Size(min = 4, message = "La contraseña debe tener al menos 4 caracteres.") String contrasenia,

        @NotBlank(message = "El tipo de usuario / rol es obligatorio.") String tipoUsuario,

        Long idCuartel,

        Long idCuerpo,

        Long idCompania) {

    public UsuarioRegistradoRequestDTO() {
        this(null, null, null, null, null, null, null, null);
    }
}
