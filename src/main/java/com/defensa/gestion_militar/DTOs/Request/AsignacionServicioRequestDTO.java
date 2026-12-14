package com.defensa.gestion_militar.DTOs.Request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AsignacionServicioRequestDTO(
        @NotNull(message = "El ID del soldado/usuario es obligatorio.") Long idUsuario,

        @NotNull(message = "El ID del servicio es obligatorio.") Long idServicio,

        @NotNull(message = "La fecha de realización es obligatoria.") @FutureOrPresent(message = "La fecha debe ser hoy o una fecha futura.") LocalDate fechaRealizacion,

        @Size(max = 255, message = "Las observaciones no pueden superar los 255 caracteres.") String observaciones) {
}
