package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.CuartelRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuartelResponseDTO;
import com.defensa.gestion_militar.Entity.CuartelEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Mappers.CuartelMapper;
import com.defensa.gestion_militar.Repositorios.Repo_Cuarteles;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CuartelService {

    @Autowired
    private Repo_Cuarteles repoCuarteles;

    @Autowired
    private CuartelMapper cuartelMapper;

    @Autowired
    private Repo_Usuarios repoUsuarios;

    public List<CuartelResponseDTO> obtenerTodosLosCuarteles() {
        return repoCuarteles.findAll().stream()
                .map(cuartelMapper::toDTO)
                .collect(Collectors.toList());
    }

    public CuartelResponseDTO obtenerCuartelPorId(Long idAdmin, Long idCuartel) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.CONSULTAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para consultar cuarteles.");
        }

        return repoCuarteles.findById(idCuartel)
                .map(cuartelMapper::toDTO)
                .orElseThrow(() -> new RuntimeException("Cuartel no encontrado con ID: " + idCuartel));
    }

    public void eliminarCuartel(Long idAdmin, Long idCuartel) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.BORRAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene rango suficiente para eliminar cuarteles.");
        }

        // 2. Regla de Negocio: No puede eliminar el cuartel al que pertenece
        if (ejecutor.getCuartel() != null && ejecutor.getCuartel().getId().equals(idCuartel)) {
            throw new RuntimeException("Denegado: No puedes eliminar el cuartel al que perteneces actualmente.");
        }

        if (!repoCuarteles.existsById(idCuartel)) {
            throw new RuntimeException("El cuartel que desea borrar ya no existe.");
        }
        repoCuarteles.deleteById(idCuartel);
    }

    public void guardarCuartel(Long idAdmin, CuartelRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.CREAR)) {
            throw new RuntimeException("Acceso Denegado: Su rango no permite crear cuarteles.");
        }

        // 2. Validaciones de negocio
        if (dto.nombreCuartel() == null || dto.nombreCuartel().trim().length() < 3) {
            throw new RuntimeException("El nombre del cuartel debe tener al menos 3 caracteres.");
        }
        if (dto.ubicacion() == null || dto.ubicacion().trim().isEmpty()) {
            throw new RuntimeException("No se puede registrar un cuartel sin ubicación geográfica.");
        }

        CuartelEntity entidad = cuartelMapper.toEntity(dto);
        repoCuarteles.save(entidad);
    }

    public CuartelResponseDTO obtenerCuartel(Long id) {
        CuartelEntity entidad = repoCuarteles.findById(id)
                .orElseThrow(() -> new RuntimeException("Cuartel no encontrado"));
        return cuartelMapper.toDTO(entidad);
    }

    public void editarCuartel(Long idAdmin, Long idCuartel, CuartelRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para editar cuarteles.");
        }

        if (dto.nombreCuartel() == null || dto.nombreCuartel().trim().isEmpty()) {
            throw new RuntimeException("El nuevo nombre del cuartel no puede estar vacío.");
        }

        CuartelEntity cuartelExistente = repoCuarteles.findById(idCuartel)
                .orElseThrow(() -> new RuntimeException("Cuartel no encontrado"));

        cuartelMapper.updateEntity(cuartelExistente, dto);
        repoCuarteles.save(cuartelExistente);
    }
}
