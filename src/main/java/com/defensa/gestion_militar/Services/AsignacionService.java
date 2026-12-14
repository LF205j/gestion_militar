package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.AsignacionServicioRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.ServicioHistorialDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.*;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Exceptions.AccesoDenegadoException;
import com.defensa.gestion_militar.Exceptions.RecursosNoEncontradoException;
import com.defensa.gestion_militar.Exceptions.ReglaNegocioException;
import com.defensa.gestion_militar.Mappers.UsuarioMapper;
import com.defensa.gestion_militar.Repositorios.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AsignacionService {

    @Autowired
    private Repo_Usuarios repoUsuario;
    @Autowired
    private Repo_Cuarteles repoCuartel;
    @Autowired
    private Repo_Cuerpos repoCuerpo;
    @Autowired
    private Repo_Companias repoCompania;
    @Autowired
    private Repo_Servicios repoServicio;
    @Autowired
    private Repo_RealizarServicio repoRealizarServicio;
    @Autowired
    private UsuarioMapper usuarioMapper;

    private void validarJerarquiaAsignacion(UsuarioEntity ejecutor, UsuarioEntity usuarioDestino) {
        if (ejecutor.getRol() != null && usuarioDestino.getRol() != null) {
            boolean esSuboficial = "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre())
                    || (ejecutor.getRol().getNivelJerarquia() != null && ejecutor.getRol().getNivelJerarquia() == 2);
            boolean esOficialDestino = "ROLE_OFICIAL".equalsIgnoreCase(usuarioDestino.getRol().getNombre())
                    || (usuarioDestino.getRol().getNivelJerarquia() != null
                            && usuarioDestino.getRol().getNivelJerarquia() >= 3);

            if (esSuboficial && esOficialDestino) {
                throw new AccesoDenegadoException(
                        "Jerarquía insuficiente: Un suboficial no puede asignar ningún tipo de recurso a un Oficial.");
            }

            int nivelEjecutor = ejecutor.getRol().getNivelJerarquia() != null ? ejecutor.getRol().getNivelJerarquia()
                    : 1;
            int nivelDestino = usuarioDestino.getRol().getNivelJerarquia() != null
                    ? usuarioDestino.getRol().getNivelJerarquia()
                    : 1;

            if (nivelEjecutor <= nivelDestino) {
                throw new AccesoDenegadoException(
                        "Jerarquía insuficiente: No puedes asignar recursos a personal de igual o mayor rango ("
                                + usuarioDestino.getRol().getNombre() + ").");
            }
        }
    }

    public UsuarioResponseDTO AsignarCuartel(Long idOficialLogueado, Long idUsuario, Long idCuartel) {
        UsuarioEntity ejecutor = repoUsuario.findById(idOficialLogueado)
                .orElseThrow(() -> new RecursosNoEncontradoException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: Su rango no permite realizar asignaciones de cuartel.");
        }

        if (ejecutor.getId().equals(idUsuario)) {
            throw new ReglaNegocioException("Denegado: No puedes reasignarte a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario a asignar no encontrado"));

        validarJerarquiaAsignacion(ejecutor, usuario);

        CuartelEntity cuartel = repoCuartel.findById(idCuartel)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuartel de destino no encontrado"));

        usuario.setCuartel(cuartel);
        return usuarioMapper.toDTO(repoUsuario.save(usuario));
    }

    public UsuarioResponseDTO AsignarCompania(Long idAdmin, Long idUsuario, Long idCompania) {
        UsuarioEntity ejecutor = repoUsuario.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException(
                    "Acceso Denegado: Su rango no permite realizar asignaciones de compañía.");
        }

        if (ejecutor.getId().equals(idUsuario)) {
            throw new ReglaNegocioException("Denegado: No puedes reasignarte a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario a asignar no encontrado"));

        validarJerarquiaAsignacion(ejecutor, usuario);

        CompaniaEntity compania = repoCompania.findById(idCompania)
                .orElseThrow(() -> new RecursosNoEncontradoException("Compañía de destino no encontrada"));

        usuario.setCompania(compania);
        return usuarioMapper.toDTO(repoUsuario.save(usuario));
    }

    public UsuarioResponseDTO asignarCompaniaSuboficial(Long idEjecutor, Long idUser, Long idCompania) {
        return AsignarCompania(idEjecutor, idUser, idCompania);
    }

    public UsuarioResponseDTO AsignarCuerpo(Long idAdmin, Long idUsuario, Long idCuerpo) {
        UsuarioEntity ejecutor = repoUsuario.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: Su rango no permite realizar asignaciones de cuerpo.");
        }

        if (ejecutor.getId().equals(idUsuario)) {
            throw new ReglaNegocioException("Denegado: No puedes reasignarte a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario a asignar no encontrado"));

        validarJerarquiaAsignacion(ejecutor, usuario);

        CuerpoEntity cuerpo = repoCuerpo.findById(idCuerpo)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuerpo de destino no encontrado"));

        usuario.setCuerpo(cuerpo);
        return usuarioMapper.toDTO(repoUsuario.save(usuario));
    }

    public ServicioHistorialDTO AsignarServicio(Long idAdmin, Long idUsuario, Long idServicio) {
        UsuarioEntity ejecutor = repoUsuario.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException(
                    "Acceso Denegado: Su rango no permite realizar asignaciones de servicio.");
        }

        if (ejecutor.getId().equals(idUsuario)) {
            throw new ReglaNegocioException("Denegado: No puedes asignarte servicios a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario a asignar no encontrado"));

        validarJerarquiaAsignacion(ejecutor, usuario);

        ServiciosEntity servicio = repoServicio.findById(idServicio)
                .orElseThrow(() -> new RecursosNoEncontradoException("Servicio de destino no encontrado"));

        int nivelUsuario = (usuario.getRol() != null && usuario.getRol().getNivelJerarquia() != null)
                ? usuario.getRol().getNivelJerarquia()
                : 1;
        Integer nivelServicio = servicio.getRango();

        if (nivelServicio != null && !nivelServicio.equals(nivelUsuario)) {
            throw new ReglaNegocioException("Denegado: Este servicio requiere rango nivel " + nivelServicio +
                    " y el usuario posee nivel " + nivelUsuario + ".");
        }

        RealizaServicioEntity realizaServicio = new RealizaServicioEntity();
        realizaServicio.setUsuario(usuario);
        realizaServicio.setServicio(servicio);
        realizaServicio.setFechaRealizacion(LocalDate.now());

        RealizaServicioEntity guardado = repoRealizarServicio.save(realizaServicio);
        return new ServicioHistorialDTO(
                guardado.getId(),
                servicio.getNombre_servicio(),
                guardado.isRealizado(),
                guardado.getFechaRealizacion());
    }

    public ServicioHistorialDTO asignarServicioConDTO(Long idAdmin, AsignacionServicioRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuario.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException(
                    "Acceso Denegado: Su rango no permite realizar asignaciones de servicio.");
        }

        if (ejecutor.getId().equals(dto.idUsuario())) {
            throw new ReglaNegocioException("Denegado: No puedes asignarte servicios a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(dto.idUsuario())
                .orElseThrow(
                        () -> new RecursosNoEncontradoException("Usuario no encontrado con ID: " + dto.idUsuario()));

        validarJerarquiaAsignacion(ejecutor, usuario);

        ServiciosEntity servicio = repoServicio.findById(dto.idServicio())
                .orElseThrow(
                        () -> new RecursosNoEncontradoException("Servicio no encontrado con ID: " + dto.idServicio()));

        int nivelUsuario = (usuario.getRol() != null && usuario.getRol().getNivelJerarquia() != null)
                ? usuario.getRol().getNivelJerarquia()
                : 1;
        Integer nivelServicio = servicio.getRango();

        if (nivelServicio != null && !nivelServicio.equals(nivelUsuario)) {
            throw new ReglaNegocioException("Denegado: Este servicio requiere rango nivel " + nivelServicio +
                    " y el usuario posee nivel " + nivelUsuario + ".");
        }

        RealizaServicioEntity realizaServicio = new RealizaServicioEntity();
        realizaServicio.setUsuario(usuario);
        realizaServicio.setServicio(servicio);
        realizaServicio.setFechaRealizacion(dto.fechaRealizacion() != null ? dto.fechaRealizacion() : LocalDate.now());
        realizaServicio.setObservaciones(dto.observaciones());

        RealizaServicioEntity guardado = repoRealizarServicio.save(realizaServicio);
        return new ServicioHistorialDTO(
                guardado.getId(),
                servicio.getNombre_servicio(),
                guardado.isRealizado(),
                guardado.getFechaRealizacion());
    }

    public List<UsuarioResponseDTO> ReasignarCuartel(Long idEjecutor, Long idNuevoCuartel, Long idViejoCuartel) {
        UsuarioEntity ejecutor = repoUsuario.findById(idEjecutor)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));
        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para reasignar cuarteles.");
        }

        CuartelEntity cuartelDestino = repoCuartel.findById(idNuevoCuartel)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuartel no encontrado"));

        List<UsuarioEntity> usuarios = repoUsuario.findByCuartelId(idViejoCuartel);
        if (usuarios.isEmpty()) {
            throw new ReglaNegocioException("No hay usuarios en el cuartel de origen para reasignar");
        }
        for (UsuarioEntity usuario : usuarios) {
            usuario.setCuartel(cuartelDestino);
        }
        return repoUsuario.saveAll(usuarios).stream()
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UsuarioResponseDTO> ReasignarCuerpo(Long idEjecutor, Long idNuevoCuerpo, Long idViejoCuerpo) {
        UsuarioEntity ejecutor = repoUsuario.findById(idEjecutor)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));
        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para reasignar cuerpos.");
        }

        CuerpoEntity cuerpoDestino = repoCuerpo.findById(idNuevoCuerpo)
                .orElseThrow(() -> new RecursosNoEncontradoException("Cuerpo no encontrado"));

        List<UsuarioEntity> usuarios = repoUsuario.findByCuerpoId(idViejoCuerpo);
        if (usuarios.isEmpty()) {
            throw new ReglaNegocioException("No hay usuarios en el cuerpo de origen para reasignar");
        }
        for (UsuarioEntity usuario : usuarios) {
            usuario.setCuerpo(cuerpoDestino);
        }
        return repoUsuario.saveAll(usuarios).stream()
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UsuarioResponseDTO> ReasignarCompania(Long idEjecutor, Long idNuevoCompania, Long idViejoCompania) {
        UsuarioEntity ejecutor = repoUsuario.findById(idEjecutor)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));
        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para reasignar compañías.");
        }

        CompaniaEntity companiaDestino = repoCompania.findById(idNuevoCompania)
                .orElseThrow(() -> new RecursosNoEncontradoException("Compania no encontrada"));

        List<UsuarioEntity> usuarios = repoUsuario.findByCompaniaId(idViejoCompania);
        if (usuarios.isEmpty()) {
            throw new ReglaNegocioException("No hay usuarios en la compañía de origen para reasignar");
        }
        for (UsuarioEntity usuario : usuarios) {
            usuario.setCompania(companiaDestino);
        }
        return repoUsuario.saveAll(usuarios).stream()
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }
}
