package com.defensa.gestion_militar.Model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RealizaServicioModel extends IdentificableModel {
    private String nombreServicio;
    private String nombreUsuario;
    private String nombreCompania;
    private String nombreCuartel;
    private String nombreComando;
    private String turno;
    private Integer rango;
    private Integer nroLista;
    private String estado;

}
