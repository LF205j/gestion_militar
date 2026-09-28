package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.CuerpoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuerpoResponseDTO;
import com.defensa.gestion_militar.Entity.CuerpoEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Mappers.CuerpoMapper;
import com.defensa.gestion_militar.Repositorios.Repo_Cuerpos;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CuerpoService {

    @Autowired
    private Repo_Cuerpos repoCuerpos;

    @Autowired
    private CuerpoMapper cuerpoMapper;

    @Autowired
    private Repo_Usuarios repoUsuarios;

    public List<CuerpoResponseDTO> obtenerTodosLosCuerpos() {
        return repoCuerpos.findAll().stream()
                .map(cuerpoMapper::toDTO)
                .collect(Collectors.toList());
    }

    public CuerpoResponseDTO obtenerCuerpoPorId(Long idAdmin, Long idCuerpo) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.CONSULTAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para consultar cuerpos militares.");
        }

        return repoCuerpos.findById(idCuerpo)
                .map(cuerpoMapper::toDTO)
                .orElseThrow(() -> new RuntimeException("Cuerpo no encontrado con ID: " + idCuerpo));
    }

    public void eliminarCuerpo(Long idAdmin, Long idCuerpo) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.BORRAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para eliminar cuerpos militares.");
        }

        // Regla de negocio: no auto-eliminar el cuerpo asignado
        if (ejecutor.getCuerpo() != null && ejecutor.getCuerpo().getId().equals(idCuerpo)) {
            throw new RuntimeException("Denegado: No puedes eliminar el cuerpo militar al que perteneces actualmente.");
        }

        if (!repoCuerpos.existsById(idCuerpo)) {
            throw new RuntimeException("El cuerpo militar que desea borrar no existe.");
        }

        repoCuerpos.deleteById(idCuerpo);
    }

    public void guardarCuerpo(Long idAdmin, CuerpoRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.CREAR)) {
            throw new RuntimeException("Acceso Denegado: Su rango no permite registrar cuerpos militares.");
        }

        CuerpoEntity entidad = cuerpoMapper.toEntity(dto);
        repoCuerpos.save(entidad);
    }

    public CuerpoResponseDTO obtenerCuerpo(Long id) {
        CuerpoEntity entidad = repoCuerpos.findById(id)
                .orElseThrow(() -> new RuntimeException("Cuerpo no encontrado"));
        return cuerpoMapper.toDTO(entidad);
    }

    public void editarCuerpo(Long idAdmin, Long idCuerpo, CuerpoRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para editar cuerpos militares.");
        }

        CuerpoEntity cuerpoExistente = repoCuerpos.findById(idCuerpo)
                .orElseThrow(() -> new RuntimeException("Cuerpo no encontrado"));

        cuerpoMapper.updateEntity(cuerpoExistente, dto);
        repoCuerpos.save(cuerpoExistente);
    }
}
