package com.defensa.gestion_militar.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;

@Entity
@Table(name = "rol")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RolEntity extends Identificable {

    @Column(nullable = false, unique = true, length = 50)
    private String nombre;
    @Column(name = "nivel_jerarquia")
    private Integer nivelJerarquia;

    @Column(name = "es_sistema")
    @Builder.Default
    private Boolean esSistema = false;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "rol_permisos", joinColumns = @JoinColumn(name = "rol_id"), inverseJoinColumns = @JoinColumn(name = "permiso_id"))
    @Builder.Default
    private Set<PermisoEntity> permisos = new HashSet<>();

    public boolean esRolSistema() {
        return Boolean.TRUE.equals(this.esSistema);
    }

    public boolean tienePermiso(Recurso recurso, Accion accion) {
        if (this.permisos == null)
            return false;
        return this.permisos.stream()
                .anyMatch(p -> p.getRecurso() == recurso && p.getAccion() == accion);
    }

    public String getRutaPortal() {
        return "/api/home";
    }

}
