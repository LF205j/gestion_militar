package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.ServiciosRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.ServiciosResponseDTO;
import com.defensa.gestion_militar.Entity.ServiciosEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Exceptions.AccesoDenegadoException;
import com.defensa.gestion_militar.Exceptions.RecursosNoEncontradoException;
import com.defensa.gestion_militar.Exceptions.ReglaNegocioException;
import com.defensa.gestion_militar.Mappers.ServiciosMapper;
import com.defensa.gestion_militar.Repositorios.Repo_RealizarServicio;
import com.defensa.gestion_militar.Repositorios.Repo_Servicios;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import com.defensa.gestion_militar.Entity.RealizaServicioEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ServicioService {

    @Autowired
    private Repo_Servicios repo_serv;

    @Autowired
    private ServiciosMapper serviciosMapper;

    @Autowired
    private Repo_RealizarServicio repo_realizarServicio;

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

    public List<ServiciosResponseDTO> obtenerTodosLosServicios() {
        return repo_serv.findAll().stream()
                .map(serviciosMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<ServiciosResponseDTO> listarServiciosActivos() {
        return repo_serv.findAll().stream()
                .filter(s -> !Boolean.FALSE.equals(s.getEstado()))
                .map(serviciosMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Page<ServiciosResponseDTO> listarServiciosPaginados(Boolean estado, int page, int size, String sortBy,
            String sortDir) {
        String campo = switch (sortBy != null ? sortBy.toLowerCase() : "id") {
            case "nombre", "nombre_servicio", "nombreservicio" -> "nombre_servicio";
            case "rango" -> "rango";
            case "estado" -> "estado";
            default -> "id";
        };
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(campo).descending() : Sort.by(campo).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), size > 0 ? size : 10, sort);

        // Regla de Negocio: Personal de nivel básico sin permiso de modificación solo
        // ve sus Servicios asignados
        UsuarioEntity ejecutor = obtenerUsuarioLogueado();
        if (ejecutor != null && !ejecutor.tieneAlcanceGlobal(Recurso.SERVICIO)) {
            List<RealizaServicioEntity> asignaciones = repo_realizarServicio.findByUsuarioId(ejecutor.getId());
            List<ServiciosEntity> serviciosAsignados = asignaciones.stream()
                    .map(RealizaServicioEntity::getServicio)
                    .filter(Objects::nonNull)
                    .filter(s -> estado == null || s.getEstado().equals(estado))
                    .distinct()
                    .collect(Collectors.toList());

            Comparator<ServiciosEntity> comparator = switch (campo) {
                case "nombre_servicio" -> Comparator.comparing(
                        s -> s.getNombre_servicio() != null ? s.getNombre_servicio().toLowerCase() : "",
                        Comparator.naturalOrder());
                case "rango" -> Comparator.comparing(
                        s -> s.getRango() != null ? s.getRango() : 0,
                        Comparator.naturalOrder());
                case "estado" -> Comparator.comparing(
                        s -> s.getEstado() != null ? s.getEstado() : false,
                        Comparator.naturalOrder());
                default -> Comparator.comparing(
                        s -> s.getId() != null ? s.getId() : 0L,
                        Comparator.naturalOrder());
            };
            if ("desc".equalsIgnoreCase(sortDir)) {
                comparator = comparator.reversed();
            }
            serviciosAsignados.sort(comparator);

            int start = (int) pageable.getOffset();
            int end = Math.min((start + pageable.getPageSize()), serviciosAsignados.size());
            List<ServiciosEntity> subLista = (start > serviciosAsignados.size()) ? Collections.emptyList()
                    : serviciosAsignados.subList(start, end);

            List<ServiciosResponseDTO> dtos = subLista.stream().map(serviciosMapper::toDTO)
                    .collect(Collectors.toList());
            return new PageImpl<>(dtos, pageable, serviciosAsignados.size());
        }

        Page<ServiciosEntity> pagina;
        if (estado != null) {
            pagina = repo_serv.findByEstado(estado, pageable);
        } else {
            pagina = repo_serv.findAll(pageable);
        }
        return pagina.map(serviciosMapper::toDTO);
    }

    public ServiciosResponseDTO obtenerServicioPorId(Long idAdmin, Long idServicio) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.CONSULTAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para consultar servicios militares.");
        }

        if (!ejecutor.tieneAlcanceGlobal(Recurso.SERVICIO)) {
            boolean asignado = repo_realizarServicio.findByUsuarioId(ejecutor.getId()).stream()
                    .anyMatch(r -> r.getServicio() != null && r.getServicio().getId().equals(idServicio));
            if (!asignado) {
                throw new AccesoDenegadoException(
                        "Acceso restringido: Solo puedes consultar tus propios servicios asignados.");
            }
        }

        return repo_serv.findById(idServicio)
                .map(serviciosMapper::toDTO)
                .orElseThrow(() -> new RecursosNoEncontradoException("Servicio no encontrado con ID: " + idServicio));
    }

    public ServiciosResponseDTO guardarServicio(Long idAdmin, ServiciosRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.CREAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: Su rol no permite crear servicios.");
        }

        if (dto.nombreServicio() == null || dto.nombreServicio().trim().length() < 3) {
            throw new ReglaNegocioException("El nombre del servicio debe tener al menos 3 caracteres.");
        }
        if (dto.descripcionServicio() == null || dto.descripcionServicio().trim().isEmpty()) {
            throw new ReglaNegocioException("No se puede registrar un servicio sin descripción.");
        }

        ServiciosEntity entidad = serviciosMapper.toEntity(dto);
        return serviciosMapper.toDTO(repo_serv.save(entidad));
    }

    public ServiciosResponseDTO eliminarServicio(Long idAdmin, Long idServicio) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.BORRAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para eliminar servicios militares.");
        }

        boolean loEstoyRealizando = ejecutor.getServiciosRealizados() != null
                && ejecutor.getServiciosRealizados().stream()
                        .anyMatch(rs -> rs.getServicio() != null && rs.getServicio().getId().equals(idServicio));

        if (loEstoyRealizando) {
            throw new ReglaNegocioException("Denegado: No puedes eliminar un servicio que tienes asignado personalmente.");
        }

        // Regla de Integridad Operativa: No dar de baja servicios asignados a efectivos
        // militares
        List<UsuarioEntity> usuariosConServicio = repoUsuarios.findByServiciosRealizados_Servicio_Id(idServicio);
        if (!usuariosConServicio.isEmpty()) {
            throw new ReglaNegocioException("Acción denegada: Existen " + usuariosConServicio.size() +
                    " efectivos militares que tienen asignado este servicio. No puede darse de baja mientras esté en ejecución.");
        }

        ServiciosEntity servicio = repo_serv.findById(idServicio)
                .orElseThrow(() -> new RecursosNoEncontradoException("El servicio que desea borrar ya no existe."));
        servicio.setEstado(false);
        return serviciosMapper.toDTO(repo_serv.save(servicio));
    }

    public ServiciosResponseDTO reactivarServicio(Long idAdmin, Long idServicio) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para reactivar servicios militares.");
        }

        ServiciosEntity servicio = repo_serv.findById(idServicio)
                .orElseThrow(() -> new RecursosNoEncontradoException("Servicio no encontrado con ID: " + idServicio));
        servicio.setEstado(true);
        return serviciosMapper.toDTO(repo_serv.save(servicio));
    }

    public ServiciosResponseDTO editarServicio(Long idAdmin, Long idServicio, ServiciosRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para editar servicios militares.");
        }

        if (dto.nombreServicio() == null || dto.nombreServicio().trim().isEmpty()) {
            throw new ReglaNegocioException("El nuevo nombre del servicio no puede estar vacío.");
        }

        ServiciosEntity servicioExistente = repo_serv.findById(idServicio)
                .orElseThrow(() -> new RecursosNoEncontradoException("Servicio no encontrado"));

        serviciosMapper.updateEntity(servicioExistente, dto);
        return serviciosMapper.toDTO(repo_serv.save(servicioExistente));
    }
}
