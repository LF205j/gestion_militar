package com.defensa.gestion_militar.Mappers;

import com.defensa.gestion_militar.DTOs.Request.ServiciosRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.ServiciosResponseDTO;
import com.defensa.gestion_militar.Entity.ServiciosEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ServiciosMapper {
    @Mapping(source = "nombre_servicio", target = "nombreServicio")
    @Mapping(source = "descripcion_servicio", target = "descripcionServicio")
    @Mapping(source = "estado", target = "estado")
    @Mapping(target = "descripcionRango", ignore = true) // El record ServiciosResponseDTO ya lo autocalcula en su
                                                         // constructor
    ServiciosResponseDTO toDTO(ServiciosEntity servicio);

    @Mapping(source = "nombreServicio", target = "nombre_servicio")
    @Mapping(source = "descripcionServicio", target = "descripcion_servicio")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "historialDeUso", ignore = true)
    ServiciosEntity toEntity(ServiciosRequestDTO dto);

    @Mapping(source = "nombreServicio", target = "nombre_servicio")
    @Mapping(source = "descripcionServicio", target = "descripcion_servicio")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "historialDeUso", ignore = true)
    void updateEntity(@MappingTarget ServiciosEntity servicioExistente, ServiciosRequestDTO dto);
}