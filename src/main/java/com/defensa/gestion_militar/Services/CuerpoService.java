package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.CuerpoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuerpoResponseDTO;
import com.defensa.gestion_militar.Entity.CuerpoEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Exceptions.AccesoDenegadoException;
import com.defensa.gestion_militar.Exceptions.RecursosNoEncontradoException;
import com.defensa.gestion_militar.Exceptions.ReglaNegocioException;
import com.defensa.gestion_militar.Mappers.CuerpoMapper;
import com.defensa.gestion_militar.Repositorios.Repo_Cuerpos;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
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

    private UsuarioEntity obtenerUsuarioLogueado() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        String email = (principal instanceof UserDetails)
                ? ((UserDetails) principal).getUsername()
                : principal.toString();
        return repoUsuarios.findByEmail(email).orElse(null);
    }

    public List<CuerpoResponseDTO> obtenerTodosLosCuerpos() {
        return repoCuerpos.findAll().stream()
                .map(cuerpoMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<CuerpoResponseDTO> listarCuerposActivos() {
        return repoCuerpos.findAll().stream()
                .filter(c -> !Boolean.FALSE.equals(c.getEstado()))
                .map(cuerpoMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Page<CuerpoResponseDTO> listarCuerposPaginados(Boolean estado, int page, int size, String sortBy, String sortDir) {
        String campo = switch (sortBy != null ? sortBy.toLowerCase() : "id") {
            case "denominacion", "denominacion_cuerpo", "denominacioncuerpo" -> "denominacion_cuerpo";
            case "estado" -> "estado";
            default -> "id";
        };
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(campo).descending() : Sort.by(campo).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), size > 0 ? size : 10, sort);

        // Regla de Negocio: Personal de nivel básico sin permiso de modificación solo ve su Cuerpo asignado
        UsuarioEntity ejecutor = obtenerUsuarioLogueado();
        if (ejecutor != null && !ejecutor.tieneAlcanceGlobal(Recurso.CUERPO)) {
            CuerpoEntity cuerpo = ejecutor.getCuerpo();
            if (cuerpo == null) {
                return Page.empty(pageable);
            }
            if (estado != null && !cuerpo.getEstado().equals(estado)) {
                return Page.empty(pageable);
            }
            return new PageImpl<>(List.of(cuerpoMapper.toDTO(cuerpo)), pageable, 1);
        }

        Page<CuerpoEntity> pagina;
        if (estado != null) {
            pagina = repoCuerpos.findByEstado(estado, pageable);
        } else {
            pagina = repoCuerpos.findAll(pageable);
        }
        return pagina.map(cuerpoMapper::toDTO);
    }

    public CuerpoResponseDTO obtenerCuerpoPorId(Long idAdmin, Long idCuerpo) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.CONSULTAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para consultar cuerpos militares.");
        }

        if (!ejecutor.tieneAlcanceGlobal(Recurso.CUERPO)) {
            if (ejecutor.getCuerpo() == null || !ejecutor.getCuerpo().getId().equals(idCuerpo)) {
                throw new AccesoDenegadoException("Acceso restringido: Solo puedes consultar tu propio cuerpo asignado.");
            }
        }

        return repoCuerpos.findById(idCuerpo)
                .map(cuerpoMapper::toDTO)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuerpo no encontrado con ID: " + idCuerpo));
    }

    public CuerpoResponseDTO eliminarCuerpo(Long idAdmin, Long idCuerpo) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.BORRAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para eliminar cuerpos militares.");
        }

        // Regla de negocio: no auto-eliminar el cuerpo asignado
        if (ejecutor.getCuerpo() != null && ejecutor.getCuerpo().getId().equals(idCuerpo)) {
            throw new ReglaNegocioException("Denegado: No puedes eliminar el cuerpo militar al que perteneces actualmente.");
        }

        // Regla de Integridad Operativa: No dar de baja cuerpos con personal militar asignado
        List<UsuarioEntity> usuariosEnCuerpo = repoUsuarios.findByCuerpoId(idCuerpo);
        if (!usuariosEnCuerpo.isEmpty()) {
            throw new ReglaNegocioException("Acción denegada: Existen " + usuariosEnCuerpo.size() +
                    " efectivos militares asignados a este cuerpo militar. Debe reasignarlos a otro cuerpo antes de darlo de baja.");
        }

        CuerpoEntity cuerpo = repoCuerpos.findById(idCuerpo)
                .orElseThrow(() -> new RecursosNoEncontradoException("El cuerpo militar que desea borrar no existe."));
        cuerpo.setEstado(false);
        return cuerpoMapper.toDTO(repoCuerpos.save(cuerpo));
    }

    public CuerpoResponseDTO reactivarCuerpo(Long idAdmin, Long idCuerpo) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para reactivar cuerpos militares.");
        }

        CuerpoEntity cuerpo = repoCuerpos.findById(idCuerpo)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuerpo no encontrado con ID: " + idCuerpo));
        cuerpo.setEstado(true);
        return cuerpoMapper.toDTO(repoCuerpos.save(cuerpo));
    }

    public CuerpoResponseDTO guardarCuerpo(Long idAdmin, CuerpoRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.CREAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: Su rango no permite registrar cuerpos militares.");
        }

        CuerpoEntity entidad = cuerpoMapper.toEntity(dto);
        return cuerpoMapper.toDTO(repoCuerpos.save(entidad));
    }

    public CuerpoResponseDTO obtenerCuerpo(Long id) {
        CuerpoEntity entidad = repoCuerpos.findById(id)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuerpo no encontrado"));
        return cuerpoMapper.toDTO(entidad);
    }

    public CuerpoResponseDTO editarCuerpo(Long idAdmin, Long idCuerpo, CuerpoRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para editar cuerpos militares.");
        }

        CuerpoEntity cuerpoExistente = repoCuerpos.findById(idCuerpo)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuerpo no encontrado"));

        cuerpoMapper.updateEntity(cuerpoExistente, dto);
        return cuerpoMapper.toDTO(repoCuerpos.save(cuerpoExistente));
    }
}
