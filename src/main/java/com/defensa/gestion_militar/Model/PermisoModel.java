package com.defensa.gestion_militar.Model;

import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PermisoModel extends IdentificableModel {
    private String nombrePermiso;
    private Recurso recurso;
    private Accion accion;

}
