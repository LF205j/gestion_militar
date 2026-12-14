package com.defensa.gestion_militar.Enum;

import java.util.Arrays;
import java.util.Optional;

public enum NivelJerarquia {
    BASICO(1, "Soldado (Básico)", "Nivel 1 (Soldado)", "Soldado / Operativo"),
    OPERATIVO(2, "Suboficial (Operativo)", "Nivel 2 (Suboficial)", "Suboficial / Intermedio"),
    COMANDO(3, "Oficial (Comando)", "Nivel 3 (Oficial)", "Oficial / Alto Mando");

    public static final int NIVEL_MIN = 1;
    public static final int NIVEL_MAX = 3;

    private final int nivel;
    private final String etiqueta;
    private final String etiquetaCorta;
    private final String descripcionServicio;

    NivelJerarquia(int nivel, String etiqueta, String etiquetaCorta, String descripcionServicio) {
        this.nivel = nivel;
        this.etiqueta = etiqueta;
        this.etiquetaCorta = etiquetaCorta;
        this.descripcionServicio = descripcionServicio;
    }

    public int getNivel() {
        return nivel;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getEtiquetaCorta() {
        return etiquetaCorta;
    }

    public String getEtiquetaCompleta() {
        return "Nivel " + nivel + " - " + etiqueta;
    }

    public String getDescripcionServicio() {
        return descripcionServicio;
    }

    public static Optional<NivelJerarquia> fromNivel(Integer nivel) {
        if (nivel == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(n -> n.nivel == nivel)
                .findFirst();
    }

    public static String descripcionServicioPorNivel(Integer nivel) {
        return fromNivel(nivel)
                .map(NivelJerarquia::getDescripcionServicio)
                .orElse("Sin rango asignado");
    }

    public static String etiquetaCortaPorNivel(Integer nivel) {
        return fromNivel(nivel)
                .map(NivelJerarquia::getEtiquetaCorta)
                .orElse(nivel != null ? "Nivel " + nivel : "Sin jerarquía");
    }
}
