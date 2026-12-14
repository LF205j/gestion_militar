package com.defensa.gestion_militar.DTOs.Request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UsuarioRegistradoRequestDTO(
        @NotBlank(message = "El nombre es obligatorio.") @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.") String nombre,

        @NotBlank(message = "El apellido es obligatorio.") @Size(max = 100, message = "El apellido no puede superar los 100 caracteres.") String apellido,

        @NotBlank(message = "El email es obligatorio.") @Email(message = "Debe ingresar un email con formato válido.") @Size(max = 30, message = "El email no puede superar los 30 caracteres.") String email,

        @NotBlank(message = "La contraseña es obligatoria.") @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres.") String contrasenia,

        @NotBlank(message = "El tipo de usuario es obligatorio.") @Pattern(regexp = "^(OFICIAL|SUBOFICIAL|SOLDADO)$", message = "El tipo de usuario debe ser OFICIAL, SUBOFICIAL o SOLDADO.") String tipoUsuario,

        @NotNull(message = "El ID del cuartel es obligatorio.") Long idCuartel,

        @NotNull(message = "El ID del cuerpo es obligatorio.") Long idCuerpo,

        @NotNull(message = "El ID de la compañía es obligatorio.") Long idCompania) {

    public UsuarioRegistradoRequestDTO() {
        this(null, null, null, null, null, null, null, null);
    }
}
