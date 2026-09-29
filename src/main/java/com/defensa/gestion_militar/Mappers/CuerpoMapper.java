package com.defensa.gestion_militar.Mappers;

import com.defensa.gestion_militar.DTOs.Request.CuerpoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuerpoResponseDTO;
import com.defensa.gestion_militar.Entity.CuerpoEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CuerpoMapper {
    @Mapping(source = "denominacion_cuerpo", target = "denominacionCuerpo")
    @Mapping(source = "estado", target = "estado")
    CuerpoResponseDTO toDTO(CuerpoEntity cuerpo);

    @Mapping(source = "denominacionCuerpo", target = "denominacion_cuerpo")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "usuarios", ignore = true)
    CuerpoEntity toEntity(CuerpoRequestDTO dto);

    // MapStruct maneja el update que tenías con @MappingTarget de forma nativa
    @Mapping(source = "denominacionCuerpo", target = "denominacion_cuerpo")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "usuarios", ignore = true)
    void updateEntity(@MappingTarget CuerpoEntity cuerpoExistente, CuerpoRequestDTO dto);
}
