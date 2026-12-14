package com.defensa.gestion_militar.Mappers;

import com.defensa.gestion_militar.DTOs.Response.RolResponseDTO;
import com.defensa.gestion_militar.Entity.PermisoEntity;
import com.defensa.gestion_militar.Entity.RolEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;
import java.util.Set;

@Mapper(componentModel = "spring")
public interface RolMapper {
    @Mapping(source = "estado", target = "estado")
    @Mapping(target = "esSistema", expression = "java(rol.esRolSistema())")
    @Mapping(target = "descripcionJerarquia", expression = "java(com.defensa.gestion_militar.Enum.NivelJerarquia.etiquetaCortaPorNivel(rol.getNivelJerarquia()))")
    @Mapping(target = "nombresPermisos", expression = "java(mapPermisos(rol.getPermisos()))")
    RolResponseDTO toDTO(RolEntity rol);

    default List<String> mapPermisos(Set<PermisoEntity> permisos) {
        if (permisos == null)
            return List.of();
        return permisos.stream()
                .map(PermisoEntity::getNombre)
                .toList();
    }
}