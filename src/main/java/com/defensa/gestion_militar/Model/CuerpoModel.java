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
public class CuerpoModel extends IdentificableModel {

    private String nombreCuerpo;
    private List<CompaniaModel> companias;
    private String nombreComando;

}