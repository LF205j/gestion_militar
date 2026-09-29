package com.defensa.gestion_militar.Mappers;

import com.defensa.gestion_militar.DTOs.Request.CuartelRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuartelResponseDTO;
import com.defensa.gestion_militar.Entity.CuartelEntity;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CuartelMapper {
    // Entidad -> ResponseDTO
    @Mapping(source = "nombre_cuartel", target = "nombreCuartel")
    @Mapping(source = "estado", target = "estado")
    @Mapping(target = "cantidadCompanias", expression = "java(cuartel.getCompanias() != null ? cuartel.getCompanias().size() : 0)")
    CuartelResponseDTO toDTO(CuartelEntity cuartel);

    // RequestDTO -> Entidad (Para crear)
    @Mapping(source = "nombreCuartel", target = "nombre_cuartel")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "usuarios", ignore = true)
    @Mapping(target = "companias", ignore = true)
    CuartelEntity toEntity(CuartelRequestDTO dto);

    // Actualizar una entidad existente (Para editar)
    @Mapping(source = "nombreCuartel", target = "nombre_cuartel")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "usuarios", ignore = true)
    @Mapping(target = "companias", ignore = true)
    void updateEntity(@MappingTarget CuartelEntity cuartelExistente, CuartelRequestDTO dto);
}