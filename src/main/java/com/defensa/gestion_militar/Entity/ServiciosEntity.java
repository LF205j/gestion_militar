package com.defensa.gestion_militar.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.*;

import java.util.List;

@Entity
@Data
@Table(name = "servicios")
@EqualsAndHashCode(callSuper = true)
@ToString(exclude = { "historialDeUso" })
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiciosEntity extends Identificable {

    @Column(name = "nombre_servicio", nullable = false)
    private String nombre_servicio;

    @Column(name = "descripcion_servicio", nullable = false)
    private String descripcion_servicio;

    @Column(name = "rango", nullable = false)
    private Integer rango; // Nivel jerárquico requerido (ver enum NivelJerarquia)

    @OneToMany(mappedBy = "servicio")
    private List<RealizaServicioEntity> historialDeUso;

    public String getNombreServicio() {
        return this.nombre_servicio;
    }

    public void setNombreServicio(String nombreServicio) {
        this.nombre_servicio = nombreServicio;
    }

    public String getDescripcionServicio() {
        return this.descripcion_servicio;
    }

    public void setDescripcionServicio(String descripcionServicio) {
        this.descripcion_servicio = descripcionServicio;
    }
}
