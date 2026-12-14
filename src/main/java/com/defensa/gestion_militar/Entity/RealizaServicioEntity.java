package com.defensa.gestion_militar.Entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Entity
@Table(name = "realiza_servicio")
@Data
@EqualsAndHashCode(callSuper = true)
public class RealizaServicioEntity extends Identificable { // <--- Ahora hereda el 'codigo'

    @ManyToOne
    @JoinColumn(name = "id_usuario")
    private UsuarioEntity usuario;

    @ManyToOne
    @JoinColumn(name = "id_servicio")
    private ServiciosEntity servicio;

    @Column(name = "fecha_realizacion", nullable = false)
    private LocalDate fechaRealizacion;

    @Column(name = "observaciones")
    private String observaciones;

    @Column(name = "realizado", nullable = false)
    private boolean realizado = false; // Por defecto false
}