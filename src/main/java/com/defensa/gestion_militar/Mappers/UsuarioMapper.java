package com.defensa.gestion_militar.Mappers;

import com.defensa.gestion_militar.DTOs.Request.UsuarioRegistradoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.RealizaServicioEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import java.util.List;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {
    @Mapping(source = "cuartel.nombre_cuartel", target = "nombreCuartel", defaultValue = "Sin asignar")
    @Mapping(source = "cuerpo.denominacion_cuerpo", target = "nombreCuerpo", defaultValue = "Sin asignar")
    @Mapping(source = "compania.actividad_principal", target = "nombreCompania", defaultValue = "Sin asignar")
    @Mapping(source = "rol.nombre", target = "tipoUsuario", defaultValue = "SIN_ROL")
    @Mapping(source = "rol.nivelJerarquia", target = "nivelJerarquia")
    @Mapping(source = "estado", target = "estado")
    @Mapping(target = "nombresServicios", expression = "java(mapServiciosRealizados(usuario.getServiciosRealizados()))")
    UsuarioResponseDTO toDTO(UsuarioEntity usuario);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "cuartel", ignore = true)
    @Mapping(target = "cuerpo", ignore = true)
    @Mapping(target = "compania", ignore = true)
    @Mapping(target = "serviciosRealizados", ignore = true)
    @Mapping(target = "rol", ignore = true)
    void updateEntityFromRegistro(UsuarioRegistradoRequestDTO dto, @MappingTarget UsuarioEntity usuario);

    default List<String> mapServiciosRealizados(List<RealizaServicioEntity> servicios) {
        if (servicios == null)
            return List.of();
        return servicios.stream()
                .filter(rs -> rs.getServicio() != null)
                .map(rs -> rs.getServicio().getNombre_servicio())
                .toList();
    }
}
