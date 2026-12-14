package com.defensa.gestion_militar.Mappers;

import com.defensa.gestion_militar.DTOs.Request.CompaniaRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CompaniaResponseDTO;
import com.defensa.gestion_militar.Entity.CompaniaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CompaniaMapper {
    @Mapping(source = "actividad_principal", target = "actividadPrincipal")
    @Mapping(source = "estado", target = "estado")
    CompaniaResponseDTO toDTO(CompaniaEntity compania);

    @Mapping(source = "actividadPrincipal", target = "actividad_principal")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "cuarteles", ignore = true)
    @Mapping(target = "usuarios", ignore = true)
    CompaniaEntity toEntity(CompaniaRequestDTO dto);

    @Mapping(source = "actividadPrincipal", target = "actividad_principal")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "cuarteles", ignore = true)
    @Mapping(target = "usuarios", ignore = true)
    void updateEntity(@MappingTarget CompaniaEntity companiaExistente, CompaniaRequestDTO dto);
}
