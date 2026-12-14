package com.defensa.gestion_militar.DTOs.Response;

import java.util.List;

public record MenuCategoriaDTO(
        String titulo,
        List<MenuSubItemDTO> subItems
) {}
