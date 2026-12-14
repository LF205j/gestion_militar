package com.defensa.gestion_militar.Mappers;

import com.defensa.gestion_militar.DTOs.Request.UsuarioRegistradoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface UsuarioRegistroMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "cuartel", ignore = true)
    @Mapping(target = "cuerpo", ignore = true)
    @Mapping(target = "compania", ignore = true)
    @Mapping(target = "serviciosRealizados", ignore = true)
    @Mapping(target = "rol", ignore = true)
    void updateEntityFromRegistro(UsuarioRegistradoRequestDTO dto, @MappingTarget UsuarioEntity entity);

}
