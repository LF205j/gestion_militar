package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.CuartelRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuartelResponseDTO;
import com.defensa.gestion_militar.Entity.CuartelEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Exceptions.AccesoDenegadoException;
import com.defensa.gestion_militar.Exceptions.RecursosNoEncontradoException;
import com.defensa.gestion_militar.Exceptions.ReglaNegocioException;
import com.defensa.gestion_militar.Mappers.CuartelMapper;
import com.defensa.gestion_militar.Repositorios.Repo_Cuarteles;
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
public class CuartelService {

    @Autowired
    private Repo_Cuarteles repoCuarteles;

    @Autowired
    private CuartelMapper cuartelMapper;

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

    public List<CuartelResponseDTO> obtenerTodosLosCuarteles() {
        return repoCuarteles.findAll().stream()
                .map(cuartelMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<CuartelResponseDTO> listarCuartelesActivos() {
        return repoCuarteles.findAll().stream()
                .filter(c -> !Boolean.FALSE.equals(c.getEstado()))
                .map(cuartelMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Page<CuartelResponseDTO> listarCuartelesPaginados(Boolean estado, int page, int size, String sortBy,
            String sortDir) {
        String campo = switch (sortBy != null ? sortBy.toLowerCase() : "id") {
            case "nombre", "nombre_cuartel", "nombrecuartel" -> "nombre_cuartel";
            case "ubicacion" -> "ubicacion";
            case "estado" -> "estado";
            default -> "id";
        };
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(campo).descending() : Sort.by(campo).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), size > 0 ? size : 10, sort);

        // Regla de Negocio: Personal de nivel básico sin permiso de modificación solo ve su Cuartel asignado
        UsuarioEntity ejecutor = obtenerUsuarioLogueado();
        if (ejecutor != null && !ejecutor.tieneAlcanceGlobal(Recurso.CUARTEL)) {
            CuartelEntity cuartel = ejecutor.getCuartel();
            if (cuartel == null) {
                return Page.empty(pageable);
            }
            if (estado != null && !cuartel.getEstado().equals(estado)) {
                return Page.empty(pageable);
            }
            return new PageImpl<>(List.of(cuartelMapper.toDTO(cuartel)), pageable, 1);
        }

        Page<CuartelEntity> pagina;
        if (estado != null) {
            pagina = repoCuarteles.findByEstado(estado, pageable);
        } else {
            pagina = repoCuarteles.findAll(pageable);
        }
        return pagina.map(cuartelMapper::toDTO);
    }

    public CuartelResponseDTO obtenerCuartelPorId(Long idAdmin, Long idCuartel) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.CONSULTAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para consultar cuarteles.");
        }

        if (!ejecutor.tieneAlcanceGlobal(Recurso.CUARTEL)) {
            if (ejecutor.getCuartel() == null || !ejecutor.getCuartel().getId().equals(idCuartel)) {
                throw new AccesoDenegadoException(
                        "Acceso restringido: Solo puedes consultar tu propio cuartel asignado.");
            }
        }

        return repoCuarteles.findById(idCuartel)
                .map(cuartelMapper::toDTO)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuartel no encontrado con ID: " + idCuartel));
    }

    public CuartelResponseDTO eliminarCuartel(Long idAdmin, Long idCuartel) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.BORRAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene rango suficiente para eliminar cuarteles.");
        }

        // 2. Regla de Negocio: No puede eliminar el cuartel al que pertenece
        if (ejecutor.getCuartel() != null && ejecutor.getCuartel().getId().equals(idCuartel)) {
            throw new ReglaNegocioException("Denegado: No puedes eliminar el cuartel al que perteneces actualmente.");
        }

        // 3. Regla de Integridad Operativa: No dar de baja cuarteles con personal
        // militar asignado
        List<UsuarioEntity> usuariosEnCuartel = repoUsuarios.findByCuartelId(idCuartel);
        if (!usuariosEnCuartel.isEmpty()) {
            throw new ReglaNegocioException("Acción denegada: Existen " + usuariosEnCuartel.size() +
                    " efectivos militares asignados a este cuartel. Debe reasignarlos a otra base antes de darlo de baja.");
        }

        CuartelEntity cuartel = repoCuarteles.findById(idCuartel)
                .orElseThrow(() -> new RecursosNoEncontradoException("El cuartel que desea borrar ya no existe."));
        cuartel.setEstado(false);
        return cuartelMapper.toDTO(repoCuarteles.save(cuartel));
    }

    public CuartelResponseDTO reactivarCuartel(Long idAdmin, Long idCuartel) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para reactivar cuarteles.");
        }

        CuartelEntity cuartel = repoCuarteles.findById(idCuartel)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuartel no encontrado con ID: " + idCuartel));
        cuartel.setEstado(true);
        return cuartelMapper.toDTO(repoCuarteles.save(cuartel));
    }

    public CuartelResponseDTO guardarCuartel(Long idAdmin, CuartelRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.CREAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: Su rango no permite crear cuarteles.");
        }

        // 2. Validaciones de negocio
        if (dto.nombreCuartel() == null || dto.nombreCuartel().trim().length() < 3) {
            throw new ReglaNegocioException("El nombre del cuartel debe tener al menos 3 caracteres.");
        }
        if (dto.ubicacion() == null || dto.ubicacion().trim().isEmpty()) {
            throw new ReglaNegocioException("No se puede registrar un cuartel sin ubicación geográfica.");
        }

        CuartelEntity entidad = cuartelMapper.toEntity(dto);
        return cuartelMapper.toDTO(repoCuarteles.save(entidad));
    }

    public CuartelResponseDTO obtenerCuartel(Long id) {
        CuartelEntity entidad = repoCuarteles.findById(id)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuartel no encontrado"));
        return cuartelMapper.toDTO(entidad);
    }

    public CuartelResponseDTO editarCuartel(Long idAdmin, Long idCuartel, CuartelRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para editar cuarteles.");
        }

        if (dto.nombreCuartel() == null || dto.nombreCuartel().trim().isEmpty()) {
            throw new ReglaNegocioException("El nuevo nombre del cuartel no puede estar vacío.");
        }

        CuartelEntity cuartelExistente = repoCuarteles.findById(idCuartel)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuartel no encontrado"));

        cuartelMapper.updateEntity(cuartelExistente, dto);
        return cuartelMapper.toDTO(repoCuarteles.save(cuartelExistente));
    }
}
