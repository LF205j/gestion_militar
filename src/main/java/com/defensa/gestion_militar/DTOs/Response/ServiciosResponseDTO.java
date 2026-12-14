package com.defensa.gestion_militar.DTOs.Response;

public record ServiciosResponseDTO(
        Long id,
        String nombreServicio,
        String descripcionServicio,
        Integer rango,
        String descripcionRango,
        Boolean estado) {
    public ServiciosResponseDTO(Long id, String nombreServicio, String descripcionServicio, Integer rango, Boolean estado) {
        this(
                id,
                nombreServicio,
                descripcionServicio,
                rango,
                switch (rango != null ? rango : 0) {
                    case 1 -> "Soldado / Operativo";
                    case 2 -> "Suboficial / Intermedio";
                    case 3 -> "Oficial / Alto Mando";
                    default -> "Sin rango asignado";
                },
                estado);
    }


    public ServiciosResponseDTO() {
        this(null, null, null, null, null, true);
    }

    public String nombre_servicio() {
        return nombreServicio;
    }

    public String getNombre_servicio() {
        return nombreServicio;
    }

    public String descripcion_servicio() {
        return descripcionServicio;
    }

    public String getDescripcion_servicio() {
        return descripcionServicio;
    }
}
