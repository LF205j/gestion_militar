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
public class CuartelModel extends IdentificableModel {
    private String nombreCuartel;
    private List<CompaniaModel> companias;

}
