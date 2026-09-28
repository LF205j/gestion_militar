package com.defensa.gestion_militar.DTOs.Request;

import jakarta.validation.constraints.NotNull;

public record AsignacionRequestDTO(
        Long idUsuario,
        Long idCuartel,
        Long idCuerpo,
        Long idCompania,
        Long idServicio) {

    public AsignacionRequestDTO(Long idUsuario, Long idCuartel, Long idCuerpo, Long idCompania) {
        this(idUsuario, idCuartel, idCuerpo, idCompania, null);
    }

    public AsignacionRequestDTO() {
        this(null, null, null, null, null);
    }

    public Long usuarioId() {
        return idUsuario;
    }

    public Long getUsuarioId() {
        return idUsuario;
    }

    public Long getIdCuartel() {
        return idCuartel;
    }

    public Long getIdCuerpo() {
        return idCuerpo;
    }

    public Long getIdCompania() {
        return idCompania;
    }

    public Long getIdServicio() {
        return idServicio;
    }
}