package com.defensa.gestion_militar.Entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@MappedSuperclass // Esta anotación es clave en Spring Boot
public abstract class Identificable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id")
    private Long id; // Usamos Long por convención de Spring

    @Column(name = "estado", nullable = false, columnDefinition = "boolean default true")
    private Boolean estado = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(Boolean estado) {
        this.estado = estado;
    }

    @PrePersist
    public void prePersist() {
        if (this.estado == null) {
            this.estado = true;
        }
    }

    @Override
    public String toString() {
        return "Identificable{" +
                "id=" + id +
                ", estado=" + estado +
                '}';
    }
}