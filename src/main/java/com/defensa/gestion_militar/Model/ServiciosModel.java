package com.defensa.gestion_militar.Model;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ServiciosModel extends IdentificableModel {

    private String nombreServicio;
    private List<UsuarioModel> usuariosAsignados;
    private List<CompaniaModel> companiasAsignadas;

}