package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.RolRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.RolResponseDTO;
import com.defensa.gestion_militar.Entity.PermisoEntity;
import com.defensa.gestion_militar.Entity.RolEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.NivelJerarquia;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Exceptions.AccesoDenegadoException;
import com.defensa.gestion_militar.Exceptions.RecursosNoEncontradoException;
import com.defensa.gestion_militar.Exceptions.ReglaNegocioException;
import com.defensa.gestion_militar.Mappers.RolMapper;
import com.defensa.gestion_militar.Repositorios.Repo_Permisos;
import com.defensa.gestion_militar.Repositorios.Repo_Roles;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class RolService {

    @Autowired
    private Repo_Roles repoRoles;

    @Autowired
    private Repo_Permisos repoPermisos;

    @Autowired
    private Repo_Usuarios repoUsuarios;

    @Autowired
    private RolMapper rolMapper;

    public List<RolResponseDTO> listarTodosLosRoles(Long idEjecutor) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        return repoRoles.findAll().stream()
                .map(rolMapper::toDTO)
                .toList();
    }

    public List<RolResponseDTO> listarRolesActivos(Long idEjecutor) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        return repoRoles.findAll().stream()
                .filter(r -> !Boolean.FALSE.equals(r.getEstado()))
                .sorted(Comparator.comparing(r -> r.getNivelJerarquia() != null ? r.getNivelJerarquia() : 0))
                .map(rolMapper::toDTO)
                .toList();
    }

    public Page<RolResponseDTO> listarRolesPaginados(Long idEjecutor, Boolean estado, int page, int size, String sortBy, String sortDir) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        String campo = switch (sortBy != null ? sortBy.toLowerCase() : "id") {
            case "nombre" -> "nombre";
            case "jerarquia", "niveljerarquia", "nivel_jerarquia" -> "nivelJerarquia";
            case "estado" -> "estado";
            default -> "id";
        };
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(campo).descending() : Sort.by(campo).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), size > 0 ? size : 10, sort);

        Page<RolEntity> pagina;
        if (estado != null) {
            pagina = repoRoles.findByEstado(estado, pageable);
        } else {
            pagina = repoRoles.findAll(pageable);
        }
        return pagina.map(rolMapper::toDTO);
    }

    public List<RolEntity> listarEntidadesRoles(Long idEjecutor) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        return repoRoles.findAll();
    }

    public RolResponseDTO obtenerRolPorId(Long idEjecutor, Long idRol) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        RolEntity rol = repoRoles.findById(idRol)
                .orElseThrow(() -> new RecursosNoEncontradoException("No se encontró ningún rol con ID: " + idRol));
        return rolMapper.toDTO(rol);
    }

    public RolEntity obtenerEntidadPorId(Long idEjecutor, Long idRol) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        return repoRoles.findById(idRol)
                .orElseThrow(() -> new RecursosNoEncontradoException("No se encontró ningún rol con ID: " + idRol));
    }

    @Transactional
    public RolResponseDTO guardarRol(Long idEjecutor, RolRequestDTO dto) {
        validarPermiso(idEjecutor, Accion.CREAR);

        if (dto.nombre() == null || dto.nombre().isBlank()) {
            throw new ReglaNegocioException("El nombre del rol es obligatorio.");
        }

        String nombreFormateado = dto.nombre().trim().toUpperCase();
        if (!nombreFormateado.startsWith("ROLE_")) {
            nombreFormateado = "ROLE_" + nombreFormateado;
        }

        if (repoRoles.findByNombre(nombreFormateado).isPresent()) {
            throw new ReglaNegocioException("Ya existe un rol con el nombre: " + nombreFormateado);
        }

        Set<PermisoEntity> permisos = new HashSet<>();
        if (dto.idsPermisos() != null && !dto.idsPermisos().isEmpty()) {
            permisos.addAll(repoPermisos.findAllById(dto.idsPermisos()));
        }

        RolEntity nuevoRol = RolEntity.builder()
                .nombre(nombreFormateado)
                .nivelJerarquia(dto.nivelJerarquia() != null ? dto.nivelJerarquia() : NivelJerarquia.BASICO.getNivel())
                .esSistema(false)
                .permisos(permisos)
                .build();

        RolEntity guardado = repoRoles.save(nuevoRol);
        return rolMapper.toDTO(guardado);
    }

    @Transactional
    public RolResponseDTO editarRol(Long idEjecutor, Long idRol, RolRequestDTO dto) {
        validarPermiso(idEjecutor, Accion.MODIFICAR);

        RolEntity rol = repoRoles.findById(idRol)
                .orElseThrow(() -> new RecursosNoEncontradoException("El rol con ID " + idRol + " no existe."));

        if (dto.nombre() != null && !dto.nombre().isBlank()) {
            String nombreFormateado = dto.nombre().trim().toUpperCase();
            if (!nombreFormateado.startsWith("ROLE_")) {
                nombreFormateado = "ROLE_" + nombreFormateado;
            }
            if (rol.esRolSistema() && !rol.getNombre().equalsIgnoreCase(nombreFormateado)) {
                throw new ReglaNegocioException("No se puede renombrar un rol protegido del sistema (" + rol.getNombre() + ").");
            }
            if (!rol.getNombre().equalsIgnoreCase(nombreFormateado)
                    && repoRoles.findByNombre(nombreFormateado).isPresent()) {
                throw new ReglaNegocioException("Ya existe otro rol con el nombre: " + nombreFormateado);
            }
            rol.setNombre(nombreFormateado);
        }

        if (dto.nivelJerarquia() != null) {
            rol.setNivelJerarquia(dto.nivelJerarquia());
        }

        Set<PermisoEntity> permisos = new HashSet<>();
        if (dto.idsPermisos() != null && !dto.idsPermisos().isEmpty()) {
            permisos.addAll(repoPermisos.findAllById(dto.idsPermisos()));
        }
        rol.setPermisos(permisos);

        RolEntity actualizado = repoRoles.save(rol);
        return rolMapper.toDTO(actualizado);
    }

    @Transactional
    public RolResponseDTO eliminarRol(Long idEjecutor, Long idRol) {
        validarPermiso(idEjecutor, Accion.BORRAR);

        RolEntity rol = repoRoles.findById(idRol)
                .orElseThrow(() -> new RecursosNoEncontradoException("El rol con ID " + idRol + " no existe."));

        if (rol.esRolSistema()) {
            throw new ReglaNegocioException("No se pueden dar de baja los roles protegidos del sistema (" + rol.getNombre() + ").");
        }

        // Regla de Integridad Operativa: No dar de baja roles asignados a usuarios activos
        if (repoUsuarios.existsByRol_Id(idRol)) {
            throw new ReglaNegocioException("Acción denegada: Existen usuarios asignados a este rol. Debe reasignarlos a otro rol antes de darlo de baja.");
        }

        rol.setEstado(false);
        return rolMapper.toDTO(repoRoles.save(rol));
    }

    @Transactional
    public RolResponseDTO reactivarRol(Long idEjecutor, Long idRol) {
        validarPermiso(idEjecutor, Accion.MODIFICAR);

        RolEntity rol = repoRoles.findById(idRol)
                .orElseThrow(() -> new RecursosNoEncontradoException("El rol con ID " + idRol + " no existe."));

        rol.setEstado(true);
        return rolMapper.toDTO(repoRoles.save(rol));
    }

    public Map<Recurso, Map<Accion, PermisoEntity>> obtenerMatrizPermisos(Long idEjecutor) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        return obtenerMatrizPermisos();
    }

    public Map<Recurso, Map<Accion, PermisoEntity>> obtenerMatrizPermisos() {
        List<PermisoEntity> todos = repoPermisos.findAll();
        Map<Recurso, Map<Accion, PermisoEntity>> matriz = new LinkedHashMap<>();
        for (Recurso r : Recurso.values()) {
            matriz.put(r, new LinkedHashMap<>());
        }
        for (PermisoEntity p : todos) {
            if (matriz.containsKey(p.getRecurso())) {
                matriz.get(p.getRecurso()).put(p.getAccion(), p);
            }
        }
        return matriz;
    }

    private void validarPermiso(Long idEjecutor, Accion accion) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idEjecutor)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado."));

        if (!ejecutor.tienePermiso(Recurso.ROL, accion)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos de " + accion.getLabel() + " sobre Roles.");
        }
    }
}
