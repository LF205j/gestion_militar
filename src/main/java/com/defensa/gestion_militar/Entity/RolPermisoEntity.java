package com.defensa.gestion_militar.Entity;

import lombok.*;

@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RolPermisoEntity extends Identificable {
    private Long rolId;
    private Long permisoId;
}
