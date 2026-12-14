package com.defensa.gestion_militar.DTOs.Response;

import java.util.List;

public record HomeResponseDTO(
        UsuarioResponseDTO usuario,
        List<ServicioHistorialDTO> servicios) {
}
