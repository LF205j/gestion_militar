package com.defensa.gestion_militar.DTOs.Response;

import java.time.LocalDateTime;

public record ErrorResponseDTO(
        LocalDateTime timestamp,
        int status,
        String error,
        String mensaje,
        String path) {

    public static ErrorResponseDTO of(int status, String error, String mensaje, String path) {
        return new ErrorResponseDTO(LocalDateTime.now(), status, error, mensaje, path);
    }

    public String toJson() {
        return "{"
                + "\"timestamp\":\"" + escaparJson(timestamp != null ? timestamp.toString() : "") + "\","
                + "\"status\":" + status + ","
                + "\"error\":\"" + escaparJson(error) + "\","
                + "\"mensaje\":\"" + escaparJson(mensaje) + "\","
                + "\"path\":\"" + escaparJson(path) + "\""
                + "}";
    }

    private static String escaparJson(String valor) {
        if (valor == null) {
            return "";
        }
        return valor
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
