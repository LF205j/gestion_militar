package com.defensa.gestion_militar.Model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public abstract class IdentificableModel {
    private Long id;
    private Boolean estado = true;
}
