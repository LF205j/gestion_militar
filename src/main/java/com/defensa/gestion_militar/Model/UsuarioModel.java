package com.defensa.gestion_militar.Model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioModel extends IdentificableModel {
    private String nombre;
    private String apellido;
    private String DNI;
    private String nombreUsuario;
    private String contrasena;
    private String rol;
    private Integer rango;
    private Integer nroLista;
    private String turno;
    private String estado;
    private String nombreCompania;
    private String nombreCuartel;
    private String nombreComando;
}