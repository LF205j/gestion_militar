package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.ServiciosRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.ServiciosResponseDTO;
import com.defensa.gestion_militar.Entity.ServiciosEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Mappers.ServiciosMapper;
import com.defensa.gestion_militar.Repositorios.Repo_RealizarServicio;
import com.defensa.gestion_militar.Repositorios.Repo_Servicios;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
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

    public List<ServiciosResponseDTO> obtenerTodosLosServicios() {
        return repo_serv.findAll().stream()
                .map(serviciosMapper::toDTO)
                .collect(Collectors.toList());
    }

    public ServiciosResponseDTO obtenerServicioPorId(Long idAdmin, Long idServicio) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.CONSULTAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para consultar servicios militares.");
        }

        return repo_serv.findById(idServicio)
                .map(serviciosMapper::toDTO)
                .orElseThrow(() -> new RuntimeException("Servicio no encontrado con ID: " + idServicio));
    }

    public void guardarServicio(Long idAdmin, ServiciosRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.CREAR)) {
            throw new RuntimeException("Acceso Denegado: Su rol no permite crear servicios.");
        }

        if (dto.nombreServicio() == null || dto.nombreServicio().trim().length() < 3) {
            throw new RuntimeException("El nombre del servicio debe tener al menos 3 caracteres.");
        }
        if (dto.descripcionServicio() == null || dto.descripcionServicio().trim().isEmpty()) {
            throw new RuntimeException("No se puede registrar un servicio sin descripción.");
        }

        ServiciosEntity entidad = serviciosMapper.toEntity(dto);
        repo_serv.save(entidad);
    }

    public void eliminarServicio(Long idAdmin, Long idServicio) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.BORRAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para eliminar servicios militares.");
        }

        boolean loEstoyRealizando = ejecutor.getServiciosRealizados() != null
                && ejecutor.getServiciosRealizados().stream()
                        .anyMatch(rs -> rs.getServicio() != null && rs.getServicio().getId().equals(idServicio));

        if (loEstoyRealizando) {
            throw new RuntimeException("Denegado: No puedes eliminar un servicio que tienes asignado personalmente.");
        }

        if (!repo_serv.existsById(idServicio)) {
            throw new RuntimeException("El servicio que desea borrar ya no existe.");
        }
        repo_serv.deleteById(idServicio);
    }

    public void editarServicio(Long idAdmin, Long idServicio, ServiciosRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuarios.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para editar servicios militares.");
        }

        if (dto.nombreServicio() == null || dto.nombreServicio().trim().isEmpty()) {
            throw new RuntimeException("El nuevo nombre del servicio no puede estar vacío.");
        }

        ServiciosEntity servicioExistente = repo_serv.findById(idServicio)
                .orElseThrow(() -> new RuntimeException("Servicio no encontrado"));

        serviciosMapper.updateEntity(servicioExistente, dto);
        repo_serv.save(servicioExistente);
    }
}
