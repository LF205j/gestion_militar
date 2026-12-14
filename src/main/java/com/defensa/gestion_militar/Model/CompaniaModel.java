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
public class CompaniaModel extends IdentificableModel {

    private String nombreCompania;
    private List<UsuarioModel> usuarios;
    private List<ServiciosModel> servicios;

}
