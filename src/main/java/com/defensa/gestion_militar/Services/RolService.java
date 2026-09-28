package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.RolRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.RolResponseDTO;
import com.defensa.gestion_militar.Entity.PermisoEntity;
import com.defensa.gestion_militar.Entity.RolEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Mappers.RolMapper;
import com.defensa.gestion_militar.Repositorios.Repo_Permisos;
import com.defensa.gestion_militar.Repositorios.Repo_Roles;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import org.springframework.beans.factory.annotation.Autowired;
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

    public List<RolEntity> listarEntidadesRoles(Long idEjecutor) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        return repoRoles.findAll();
    }

    public RolResponseDTO obtenerRolPorId(Long idEjecutor, Long idRol) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        RolEntity rol = repoRoles.findById(idRol)
                .orElseThrow(() -> new RuntimeException("No se encontró ningún rol con ID: " + idRol));
        return rolMapper.toDTO(rol);
    }

    public RolEntity obtenerEntidadPorId(Long idEjecutor, Long idRol) {
        validarPermiso(idEjecutor, Accion.CONSULTAR);
        return repoRoles.findById(idRol)
                .orElseThrow(() -> new RuntimeException("No se encontró ningún rol con ID: " + idRol));
    }

    @Transactional
    public RolResponseDTO guardarRol(Long idEjecutor, RolRequestDTO dto) {
        validarPermiso(idEjecutor, Accion.CREAR);

        if (dto.nombre() == null || dto.nombre().isBlank()) {
            throw new RuntimeException("El nombre del rol es obligatorio.");
        }

        String nombreFormateado = dto.nombre().trim().toUpperCase();
        if (!nombreFormateado.startsWith("ROLE_")) {
            nombreFormateado = "ROLE_" + nombreFormateado;
        }

        if (repoRoles.findByNombre(nombreFormateado).isPresent()) {
            throw new RuntimeException("Ya existe un rol con el nombre: " + nombreFormateado);
        }

        Set<PermisoEntity> permisos = new HashSet<>();
        if (dto.idsPermisos() != null && !dto.idsPermisos().isEmpty()) {
            permisos.addAll(repoPermisos.findAllById(dto.idsPermisos()));
        }

        RolEntity nuevoRol = RolEntity.builder()
                .nombre(nombreFormateado)
                .nivelJerarquia(dto.nivelJerarquia() != null ? dto.nivelJerarquia() : 1)
                .permisos(permisos)
                .build();

        RolEntity guardado = repoRoles.save(nuevoRol);
        return rolMapper.toDTO(guardado);
    }

    @Transactional
    public RolResponseDTO editarRol(Long idEjecutor, Long idRol, RolRequestDTO dto) {
        validarPermiso(idEjecutor, Accion.MODIFICAR);

        RolEntity rol = repoRoles.findById(idRol)
                .orElseThrow(() -> new RuntimeException("El rol con ID " + idRol + " no existe."));

        if (dto.nombre() != null && !dto.nombre().isBlank()) {
            String nombreFormateado = dto.nombre().trim().toUpperCase();
            if (!nombreFormateado.startsWith("ROLE_")) {
                nombreFormateado = "ROLE_" + nombreFormateado;
            }
            if (!rol.getNombre().equalsIgnoreCase(nombreFormateado)
                    && repoRoles.findByNombre(nombreFormateado).isPresent()) {
                throw new RuntimeException("Ya existe otro rol con el nombre: " + nombreFormateado);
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
    public void eliminarRol(Long idEjecutor, Long idRol) {
        validarPermiso(idEjecutor, Accion.BORRAR);

        RolEntity rol = repoRoles.findById(idRol)
                .orElseThrow(() -> new RuntimeException("El rol con ID " + idRol + " no existe."));

        if ("ROLE_OFICIAL".equals(rol.getNombre()) || "ROLE_SUBOFICIAL".equals(rol.getNombre())
                || "ROLE_SOLDADO".equals(rol.getNombre())) {
            throw new RuntimeException("No se pueden eliminar los roles base del sistema (" + rol.getNombre() + ").");
        }

        if (repoUsuarios.existsByRol_Id(idRol)) {
            throw new RuntimeException("No se puede eliminar el rol porque tiene usuarios asignados. Reasigne esos usuarios antes de borrarlo.");
        }

        repoRoles.delete(rol);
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
                .orElseThrow(() -> new RuntimeException("Usuario ejecutor no encontrado."));

        if (!ejecutor.tienePermiso(Recurso.ROL, accion)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos de " + accion.getLabel() + " sobre Roles.");
        }
    }
}
