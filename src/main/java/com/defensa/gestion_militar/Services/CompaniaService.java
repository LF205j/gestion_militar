package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.CompaniaRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CompaniaResponseDTO;
import com.defensa.gestion_militar.Entity.CompaniaEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Mappers.CompaniaMapper;
import com.defensa.gestion_militar.Repositorios.Repo_Companias;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CompaniaService {

    @Autowired
    private Repo_Companias repoCompanias;

    @Autowired
    private Repo_Usuarios repoUsuarios;

    @Autowired
    private CompaniaMapper companiaMapper;

    public List<CompaniaResponseDTO> obtenerTodasLasCompanias() {
        return repoCompanias.findAll().stream()
                .map(companiaMapper::toDTO)
                .collect(Collectors.toList());
    }

    public CompaniaResponseDTO obtenerCompaniaPorId(Long idAdmin, Long idCompania) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.CONSULTAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para consultar compañías militares.");
        }

        return repoCompanias.findById(idCompania)
                .map(companiaMapper::toDTO)
                .orElseThrow(() -> new RuntimeException("Compañía no encontrada con ID: " + idCompania));
    }

    public void eliminarCompania(Long idAdmin, Long idCompania) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.BORRAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para eliminar compañías militares.");
        }

        // Regla de Negocio: No puede eliminar la compañía a la que pertenece
        // actualmente
        if (ejecutor.getCompania() != null && ejecutor.getCompania().getId().equals(idCompania)) {
            throw new RuntimeException("Denegado: No puedes eliminar la compañía a la que perteneces actualmente.");
        }

        if (!repoCompanias.existsById(idCompania)) {
            throw new RuntimeException("La compañía que desea borrar ya no existe.");
        }
        repoCompanias.deleteById(idCompania);
    }

    public void guardarCompania(Long idAdmin, CompaniaRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.CREAR)) {
            throw new RuntimeException("Acceso Denegado: Su rol no permite crear compañías.");
        }

        if (dto.actividadPrincipal() == null || dto.actividadPrincipal().trim().length() < 3) {
            throw new RuntimeException("La actividad principal debe tener al menos 3 caracteres.");
        }

        CompaniaEntity entidad = companiaMapper.toEntity(dto);
        repoCompanias.save(entidad);
    }

    public CompaniaResponseDTO obtenerCompania(Long id) {
        CompaniaEntity entidad = repoCompanias.findById(id)
                .orElseThrow(() -> new RuntimeException("Compañía no encontrada"));
        return companiaMapper.toDTO(entidad);
    }

    public void editarCompania(Long idAdmin, Long idCompania, CompaniaRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para editar compañías.");
        }

        if (dto.actividadPrincipal() == null || dto.actividadPrincipal().trim().isEmpty()) {
            throw new RuntimeException("La actividad principal de la compañía no puede estar vacía.");
        }

        CompaniaEntity companiaExistente = repoCompanias.findById(idCompania)
                .orElseThrow(() -> new RuntimeException("Compañía no encontrada"));

        companiaMapper.updateEntity(companiaExistente, dto);
        repoCompanias.save(companiaExistente);
    }
}
