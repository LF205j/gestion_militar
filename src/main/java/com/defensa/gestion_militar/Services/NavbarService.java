package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Response.MenuCategoriaDTO;
import com.defensa.gestion_militar.DTOs.Response.MenuSubItemDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service("navbarService")
public class NavbarService {

    @Autowired
    private UsuariosService usuariosService;

    public List<MenuCategoriaDTO> obtenerMenu() {
        UsuarioEntity usuario;
        try {
            usuario = usuariosService.obtenerUsuarioLogueado();
        } catch (Exception e) {
            return Collections.emptyList();
        }

        if (usuario == null || usuario.getRol() == null) {
            return Collections.emptyList();
        }

        List<MenuCategoriaDTO> menu = new ArrayList<>();

        // 1. Iteración 100% genérica sobre cualquier Recurso y Acción
        for (Recurso recurso : Recurso.values()) {
            List<MenuSubItemDTO> subItems = new ArrayList<>();

            for (Accion accion : Accion.values()) {
                // Validación PURA de permisos RBAC: sin importar el nombre del rol
                if (usuario.tienePermiso(recurso, accion)) {
                    String url = "/api/" + recurso.getSlug() + "/" + accion.getSlug();
                    subItems.add(new MenuSubItemDTO(accion.getLabel(), url));
                }
            }

            // Si el rol tiene al menos un permiso en este recurso, se agrega la categoría
            if (!subItems.isEmpty()) {
                menu.add(new MenuCategoriaDTO(recurso.getTitulo(), subItems));
            }
        }

        // 2. Sección dinámica de Asignaciones según permisos de modificación
        if (usuario.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)
                || usuario.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)
                || usuario.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)
                || usuario.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {

            List<MenuSubItemDTO> asignacionItems = new ArrayList<>();
            asignacionItems.add(new MenuSubItemDTO("Consultar Asignaciones", "/api/asignacion/consultar"));

            if (usuario.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)) {
                asignacionItems.add(new MenuSubItemDTO("Asignar Cuartel", "/api/asignacion/asignar/cuartel"));
            }
            if (usuario.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)) {
                asignacionItems.add(new MenuSubItemDTO("Asignar Compañía", "/api/asignacion/asignar/compania"));
            }
            if (usuario.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)) {
                asignacionItems.add(new MenuSubItemDTO("Asignar Cuerpo", "/api/asignacion/asignar/cuerpo"));
            }
            if (usuario.tienePermiso(Recurso.SERVICIO, Accion.MODIFICAR)) {
                asignacionItems.add(new MenuSubItemDTO("Asignar Servicio", "/api/asignacion/asignar/servicio"));
            }
            if (usuario.tienePermiso(Recurso.CUARTEL, Accion.MODIFICAR)
                    || usuario.tienePermiso(Recurso.COMPANIA, Accion.MODIFICAR)
                    || usuario.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)) {
                asignacionItems.add(new MenuSubItemDTO("Reasignación Masiva", "/api/asignacion/reasignar"));
            }

            menu.add(new MenuCategoriaDTO("Asignaciones", asignacionItems));
        }

        return menu;
    }
}
