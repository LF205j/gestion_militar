package com.defensa.gestion_militar.DTOs.Response;

public record AsignacionResponseDTO(
        Long idUsuario,
        String nombreCompleto,
        Long idCuartel,
        String nombreCuartel,
        Long idCuerpo,
        String nombreCuerpo,
        Long idCompania,
        String actividadCompania,
        String mensajeConfirmacion) {
    // Constructor auxiliar de conveniencia
    public AsignacionResponseDTO(Long idUsuario, String nombreCompleto, Long idCuartel, String nombreCuartel,
            Long idCuerpo, String nombreCuerpo, Long idCompania, String actividadCompania) {
        this(idUsuario, nombreCompleto, idCuartel, nombreCuartel, idCuerpo, nombreCuerpo, idCompania, actividadCompania,
                "Asignación actualizada con éxito");
    }
}