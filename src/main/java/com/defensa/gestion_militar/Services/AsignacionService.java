package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.AsignacionServicioRequestDTO;
import com.defensa.gestion_militar.Entity.*;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Repositorios.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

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

    private void validarJerarquiaAsignacion(UsuarioEntity ejecutor, UsuarioEntity usuarioDestino) {
        if (ejecutor.getRol() != null && usuarioDestino.getRol() != null) {
            boolean esSuboficial = "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre()) 
                                   || (ejecutor.getRol().getNivelJerarquia() != null && ejecutor.getRol().getNivelJerarquia() == 2);
            boolean esOficialDestino = "ROLE_OFICIAL".equalsIgnoreCase(usuarioDestino.getRol().getNombre()) 
                                   || (usuarioDestino.getRol().getNivelJerarquia() != null && usuarioDestino.getRol().getNivelJerarquia() >= 3);

            if (esSuboficial && esOficialDestino) {
                throw new RuntimeException("Jerarquía insuficiente: Un suboficial no puede asignar ningún tipo de recurso a un Oficial.");
            }

            int nivelEjecutor = ejecutor.getRol().getNivelJerarquia() != null ? ejecutor.getRol().getNivelJerarquia() : 1;
            int nivelDestino = usuarioDestino.getRol().getNivelJerarquia() != null ? usuarioDestino.getRol().getNivelJerarquia() : 1;

            if (nivelEjecutor <= nivelDestino) {
                throw new RuntimeException("Jerarquía insuficiente: No puedes asignar recursos a personal de igual o mayor rango (" + usuarioDestino.getRol().getNombre() + ").");
            }
        }
    }

    public void AsignarCuartel(Long idOficialLogueado, Long idUsuario, Long idCuartel) {
        UsuarioEntity ejecutor = repoUsuario.findById(idOficialLogueado)
                .orElseThrow(() -> new RuntimeException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: Su rango no permite realizar asignaciones de cuartel.");
        }

        if (ejecutor.getId().equals(idUsuario)) {
            throw new RuntimeException("Denegado: No puedes reasignarte a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario a asignar no encontrado"));

        validarJerarquiaAsignacion(ejecutor, usuario);

        CuartelEntity cuartel = repoCuartel.findById(idCuartel)
                .orElseThrow(() -> new RuntimeException("Cuartel de destino no encontrado"));

        usuario.setCuartel(cuartel);
        repoUsuario.save(usuario);
    }

    public void AsignarCompania(Long idAdmin, Long idUsuario, Long idCompania) {
        UsuarioEntity ejecutor = repoUsuario.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: Su rango no permite realizar asignaciones de compañía.");
        }

        if (ejecutor.getId().equals(idUsuario)) {
            throw new RuntimeException("Denegado: No puedes reasignarte a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario a asignar no encontrado"));

        validarJerarquiaAsignacion(ejecutor, usuario);

        CompaniaEntity compania = repoCompania.findById(idCompania)
                .orElseThrow(() -> new RuntimeException("Compañía de destino no encontrada"));

        usuario.setCompania(compania);
        repoUsuario.save(usuario);
    }

    public void asignarCompaniaSuboficial(Long idEjecutor, Long idUser, Long idCompania) {
        AsignarCompania(idEjecutor, idUser, idCompania);
    }

    public void AsignarCuerpo(Long idAdmin, Long idUsuario, Long idCuerpo) {
        UsuarioEntity ejecutor = repoUsuario.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: Su rango no permite realizar asignaciones de cuerpo.");
        }

        if (ejecutor.getId().equals(idUsuario)) {
            throw new RuntimeException("Denegado: No puedes reasignarte a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario a asignar no encontrado"));

        validarJerarquiaAsignacion(ejecutor, usuario);

        CuerpoEntity cuerpo = repoCuerpo.findById(idCuerpo)
                .orElseThrow(() -> new RuntimeException("Cuerpo de destino no encontrado"));

        usuario.setCuerpo(cuerpo);
        repoUsuario.save(usuario);
    }

    public void AsignarServicio(Long idAdmin, Long idUsuario, Long idServicio) {
        UsuarioEntity ejecutor = repoUsuario.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: Su rango no permite realizar asignaciones de servicio.");
        }

        if (ejecutor.getId().equals(idUsuario)) {
            throw new RuntimeException("Denegado: No puedes asignarte servicios a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario a asignar no encontrado"));

        validarJerarquiaAsignacion(ejecutor, usuario);

        ServiciosEntity servicio = repoServicio.findById(idServicio)
                .orElseThrow(() -> new RuntimeException("Servicio de destino no encontrado"));

        int nivelUsuario = (usuario.getRol() != null && usuario.getRol().getNivelJerarquia() != null)
                ? usuario.getRol().getNivelJerarquia()
                : 1;
        Integer nivelServicio = servicio.getRango();

        if (nivelServicio != null && !nivelServicio.equals(nivelUsuario)) {
            throw new RuntimeException("Denegado: Este servicio requiere rango nivel " + nivelServicio +
                    " y el usuario posee nivel " + nivelUsuario + ".");
        }

        RealizaServicioEntity realizaServicio = new RealizaServicioEntity();
        realizaServicio.setUsuario(usuario);
        realizaServicio.setServicio(servicio);
        realizaServicio.setFechaRealizacion(LocalDate.now());

        repoRealizarServicio.save(realizaServicio);
    }

    public void asignarServicioConDTO(Long idAdmin, AsignacionServicioRequestDTO dto) {
        UsuarioEntity ejecutor = repoUsuario.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Oficial ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: Su rango no permite realizar asignaciones de servicio.");
        }

        if (ejecutor.getId().equals(dto.idUsuario())) {
            throw new RuntimeException("Denegado: No puedes asignarte servicios a ti mismo.");
        }

        UsuarioEntity usuario = repoUsuario.findById(dto.idUsuario())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + dto.idUsuario()));

        validarJerarquiaAsignacion(ejecutor, usuario);

        ServiciosEntity servicio = repoServicio.findById(dto.idServicio())
                .orElseThrow(() -> new RuntimeException("Servicio no encontrado con ID: " + dto.idServicio()));

        int nivelUsuario = (usuario.getRol() != null && usuario.getRol().getNivelJerarquia() != null)
                ? usuario.getRol().getNivelJerarquia()
                : 1;
        Integer nivelServicio = servicio.getRango();

        if (nivelServicio != null && !nivelServicio.equals(nivelUsuario)) {
            throw new RuntimeException("Denegado: Este servicio requiere rango nivel " + nivelServicio +
                    " y el usuario posee nivel " + nivelUsuario + ".");
        }

        RealizaServicioEntity realizaServicio = new RealizaServicioEntity();
        realizaServicio.setUsuario(usuario);
        realizaServicio.setServicio(servicio);
        realizaServicio.setFechaRealizacion(dto.fechaRealizacion() != null ? dto.fechaRealizacion() : LocalDate.now());
        realizaServicio.setObservaciones(dto.observaciones());

        repoRealizarServicio.save(realizaServicio);
    }

    public void ReasignarCuartel(Long idNuevoCuartel, Long idViejoCuartel) {
        CuartelEntity cuartelDestino = repoCuartel.findById(idNuevoCuartel)
                .orElseThrow(() -> new RuntimeException("Cuartel no encontrado"));

        List<UsuarioEntity> usuarios = repoUsuario.findByCuartelId(idViejoCuartel);
        if (usuarios.isEmpty()) {
            throw new RuntimeException("No hay usuarios en el cuartel de origen para reasignar");
        }
        for (UsuarioEntity usuario : usuarios) {
            usuario.setCuartel(cuartelDestino);
        }
        repoUsuario.saveAll(usuarios);
    }

    public void ReasignarCuerpo(Long idNuevoCuerpo, Long idViejoCuerpo) {
        CuerpoEntity cuerpoDestino = repoCuerpo.findById(idNuevoCuerpo)
                .orElseThrow(() -> new RuntimeException("Cuerpo no encontrado"));

        List<UsuarioEntity> usuarios = repoUsuario.findByCuerpoId(idViejoCuerpo);
        if (usuarios.isEmpty()) {
            throw new RuntimeException("No hay usuarios en el cuerpo de origen para reasignar");
        }
        for (UsuarioEntity usuario : usuarios) {
            usuario.setCuerpo(cuerpoDestino);
        }
        repoUsuario.saveAll(usuarios);
    }

    public void ReasignarCompania(Long idNuevoCompania, Long idViejoCompania) {
        CompaniaEntity companiaDestino = repoCompania.findById(idNuevoCompania)
                .orElseThrow(() -> new RuntimeException("Compania no encontrada"));

        List<UsuarioEntity> usuarios = repoUsuario.findByCompaniaId(idViejoCompania);
        if (usuarios.isEmpty()) {
            throw new RuntimeException("No hay usuarios en la compañía de origen para reasignar");
        }
        for (UsuarioEntity usuario : usuarios) {
            usuario.setCompania(companiaDestino);
        }
        repoUsuario.saveAll(usuarios);
    }
}
