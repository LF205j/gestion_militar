package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.CompaniaRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CompaniaResponseDTO;
import com.defensa.gestion_militar.Entity.CompaniaEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Exceptions.AccesoDenegadoException;
import com.defensa.gestion_militar.Exceptions.RecursosNoEncontradoException;
import com.defensa.gestion_militar.Exceptions.ReglaNegocioException;
import com.defensa.gestion_militar.Mappers.CompaniaMapper;
import com.defensa.gestion_militar.Repositorios.Repo_Companias;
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
public class CompaniaService {

    @Autowired
    private Repo_Companias repoCompanias;

    @Autowired
    private Repo_Usuarios repoUsuarios;

    @Autowired
    private CompaniaMapper companiaMapper;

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

    public List<CompaniaResponseDTO> obtenerTodasLasCompanias() {
        return repoCompanias.findAll().stream()
                .map(companiaMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<CompaniaResponseDTO> listarCompaniasActivas() {
        return repoCompanias.findAll().stream()
                .filter(c -> !Boolean.FALSE.equals(c.getEstado()))
                .map(companiaMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Page<CompaniaResponseDTO> listarCompaniasPaginadas(Boolean estado, int page, int size, String sortBy, String sortDir) {
        String campo = switch (sortBy != null ? sortBy.toLowerCase() : "id") {
            case "actividad", "actividad_principal", "actividadprincipal" -> "actividad_principal";
            case "estado" -> "estado";
            default -> "id";
        };
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(campo).descending() : Sort.by(campo).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), size > 0 ? size : 10, sort);

        // Regla de Negocio: Personal de nivel básico sin permiso de modificación solo ve su Compañía asignada
        UsuarioEntity ejecutor = obtenerUsuarioLogueado();
        if (ejecutor != null && !ejecutor.tieneAlcanceGlobal(Recurso.COMPANIA)) {
            CompaniaEntity compania = ejecutor.getCompania();
            if (compania == null) {
                return Page.empty(pageable);
            }
            if (estado != null && !compania.getEstado().equals(estado)) {
                return Page.empty(pageable);
            }
            return new PageImpl<>(List.of(companiaMapper.toDTO(compania)), pageable, 1);
        }

        Page<CompaniaEntity> pagina;
        if (estado != null) {
            pagina = repoCompanias.findByEstado(estado, pageable);
        } else {
            pagina = repoCompanias.findAll(pageable);
        }
        return pagina.map(companiaMapper::toDTO);
    }

    public CompaniaResponseDTO obtenerCompaniaPorId(Long idAdmin, Long idCompania) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.CONSULTAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para consultar compañías militares.");
        }

        if (!ejecutor.tieneAlcanceGlobal(Recurso.COMPANIA)) {
            if (ejecutor.getCompania() == null || !ejecutor.getCompania().getId().equals(idCompania)) {
                throw new AccesoDenegadoException("Acceso restringido: Solo puedes consultar tu propia compañía asignada.");
            }
        }

        return repoCompanias.findById(idCompania)
                .map(companiaMapper::toDTO)
                .orElseThrow(() -> new RecursosNoEncontradoException("Compañía no encontrada con ID: " + idCompania));
    }

    public CompaniaResponseDTO eliminarCompania(Long idAdmin, Long idCompania) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.BORRAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para eliminar compañías militares.");
        }

        // Regla de Negocio: No puede eliminar la compañía a la que pertenece actualmente
        if (ejecutor.getCompania() != null && ejecutor.getCompania().getId().equals(idCompania)) {
            throw new ReglaNegocioException("Denegado: No puedes eliminar la compañía a la que perteneces actualmente.");
        }

        // Regla de Integridad Operativa: No dar de baja compañías con personal militar asignado
        List<UsuarioEntity> usuariosEnCompania = repoUsuarios.findByCompaniaId(idCompania);
        if (!usuariosEnCompania.isEmpty()) {
            throw new ReglaNegocioException("Acción denegada: Existen " + usuariosEnCompania.size() +
                    " efectivos militares asignados a esta compañía. Debe reasignarlos a otra unidad antes de darla de baja.");
        }

        CompaniaEntity compania = repoCompanias.findById(idCompania)
                .orElseThrow(() -> new RecursosNoEncontradoException("La compañía que desea borrar ya no existe."));
        compania.setEstado(false);
        return companiaMapper.toDTO(repoCompanias.save(compania));
    }

    public CompaniaResponseDTO reactivarCompania(Long idAdmin, Long idCompania) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para reactivar compañías.");
        }

        CompaniaEntity compania = repoCompanias.findById(idCompania)
                .orElseThrow(() -> new RecursosNoEncontradoException("Compañía no encontrada con ID: " + idCompania));
        compania.setEstado(true);
        return companiaMapper.toDTO(repoCompanias.save(compania));
    }

    public CompaniaResponseDTO guardarCompania(Long idAdmin, CompaniaRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.CREAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: Su rol no permite crear compañías.");
        }

        if (dto.actividadPrincipal() == null || dto.actividadPrincipal().trim().length() < 3) {
            throw new ReglaNegocioException("La actividad principal debe tener al menos 3 caracteres.");
        }

        CompaniaEntity entidad = companiaMapper.toEntity(dto);
        return companiaMapper.toDTO(repoCompanias.save(entidad));
    }

    public CompaniaResponseDTO obtenerCompania(Long id) {
        CompaniaEntity entidad = repoCompanias.findById(id)
                .orElseThrow(() -> new RecursosNoEncontradoException("Compañía no encontrada"));
        return companiaMapper.toDTO(entidad);
    }

    public CompaniaResponseDTO editarCompania(Long idAdmin, Long idCompania, CompaniaRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para editar compañías.");
        }

        if (dto.actividadPrincipal() == null || dto.actividadPrincipal().trim().isEmpty()) {
            throw new ReglaNegocioException("La actividad principal de la compañía no puede estar vacía.");
        }

        CompaniaEntity companiaExistente = repoCompanias.findById(idCompania)
                .orElseThrow(() -> new RecursosNoEncontradoException("Compañía no encontrada"));

        companiaMapper.updateEntity(companiaExistente, dto);
        return companiaMapper.toDTO(repoCompanias.save(companiaExistente));
    }
}
