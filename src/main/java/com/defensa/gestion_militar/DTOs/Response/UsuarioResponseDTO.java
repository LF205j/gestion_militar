package com.defensa.gestion_militar.DTOs.Response;

import java.util.List;

public record UsuarioResponseDTO(
        Long id,
        String nombre,
        String apellido,
        String email,
        String tipoUsuario,
        Integer nivelJerarquia,
        String nombreCuartel,
        String nombreCuerpo,
        String nombreCompania,
        List<String> nombresServicios,
        Boolean estado) {

    public UsuarioResponseDTO() {
        this(null, null, null, null, null, null, null, null, null, null, true);
    }
}