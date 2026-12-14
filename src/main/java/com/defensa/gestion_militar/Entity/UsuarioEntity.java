package com.defensa.gestion_militar.Entity;

import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.NivelJerarquia;
import com.defensa.gestion_militar.Enum.Recurso;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "usuario")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(exclude = { "cuartel", "cuerpo", "compania", "serviciosRealizados" })
public class UsuarioEntity extends Identificable {

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 100)
    private String apellido;

    @Column(name = "email", nullable = false, unique = true, length = 30)
    private String email;

    @Column(name = "contrasenia", nullable = false, length = 255)
    private String contrasenia;

    @ManyToOne
    @JoinColumn(name = "id_compania")
    private CompaniaEntity compania;

    @ManyToOne
    @JoinColumn(name = "id_cuerpo")
    private CuerpoEntity cuerpo;

    @ManyToOne
    @JoinColumn(name = "id_cuartel")
    private CuartelEntity cuartel;

    @OneToMany(mappedBy = "usuario")
    private List<RealizaServicioEntity> serviciosRealizados;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_rol")
    private RolEntity rol;

    public boolean tienePermiso(Recurso recurso, Accion accion) {
        return this.rol != null && this.rol.tienePermiso(recurso, accion);
    }

    public String getNombreRol() {
        return (this.rol != null && this.rol.getNombre() != null) ? this.rol.getNombre() : "SIN_ROL";
    }

    public int getNivelJerarquia() {
        return (this.rol != null && this.rol.getNivelJerarquia() != null)
                ? this.rol.getNivelJerarquia()
                : NivelJerarquia.BASICO.getNivel();
    }

    public boolean tieneAlcanceGlobal(Recurso recurso) {
        return this.getNivelJerarquia() > NivelJerarquia.BASICO.getNivel()
                || this.tienePermiso(recurso, Accion.MODIFICAR);
    }
}
