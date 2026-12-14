package com.defensa.gestion_militar.DTOs.Response;

import java.time.LocalDate;

public record AsignacionServicioResponseDTO(
        Long idRealizaServicio,
        Long idUsuario,
        String nombreCompletoUsuario,
        Long idServicio,
        String nombreServicio,
        LocalDate fechaRealizacion,
        boolean realizado,
        String observaciones) {
}
