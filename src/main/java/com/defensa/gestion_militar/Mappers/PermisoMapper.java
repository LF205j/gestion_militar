package com.defensa.gestion_militar.Mappers;

import com.defensa.gestion_militar.DTOs.Request.PermisoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.PermisoResponseDTO;
import com.defensa.gestion_militar.Entity.PermisoEntity;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PermisoMapper {
    @Mapping(source = "recurso", target = "recurso")
    @Mapping(source = "accion", target = "accion")
    PermisoResponseDTO toDTO(PermisoEntity permiso);

    @Mapping(target = "id", ignore = true)
    PermisoEntity toEntity(PermisoRequestDTO dto);
}