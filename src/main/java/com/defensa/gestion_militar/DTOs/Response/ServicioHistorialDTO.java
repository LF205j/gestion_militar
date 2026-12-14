package com.defensa.gestion_militar.DTOs.Response;

import java.time.LocalDate;

public record ServicioHistorialDTO(
        Long idRealizaServicio,
        String nombreServicio,
        boolean realizado,
        LocalDate fecha) {
}
