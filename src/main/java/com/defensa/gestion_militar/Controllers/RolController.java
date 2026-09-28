package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.RolRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.RolResponseDTO;
import com.defensa.gestion_militar.Entity.PermisoEntity;
import com.defensa.gestion_militar.Entity.RolEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Services.RolService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/api/rol")
public class RolController {

    @Autowired
    private RolService rolService;

    @Autowired
    private UsuariosService usuariosService;

    // ==========================================
    // CONSULTAS
    // ==========================================

    @GetMapping("/consultar")
    public String consultarRoles(Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            List<RolResponseDTO> roles = rolService.listarTodosLosRoles(usuario.getId());
            model.addAttribute("roles", roles);
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("targetAction", "/api/rol/consultar");
        model.addAttribute("rolDto", new RolResponseDTO());
        return "Gestion/Consultar/consultarRol";
    }

    @PostMapping("/consultar")
    public String consultarRolPorId(@RequestParam("id") Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            RolResponseDTO rol = rolService.obtenerRolPorId(usuario.getId(), id);
            model.addAttribute("rolEncontrado", rol);
        } catch (Exception e) {
            model.addAttribute("error", "No se encontró ningún rol con ID: " + id);
        }
        try {
            model.addAttribute("roles", rolService.listarTodosLosRoles(usuario.getId()));
        } catch (Exception ignored) {
        }

        model.addAttribute("targetAction", "/api/rol/consultar");
        model.addAttribute("rolDto", new RolResponseDTO(id, null, null, List.of()));
        return "Gestion/Consultar/consultarRol";
    }

    // ==========================================
    // AGREGAR
    // ==========================================

    @GetMapping("/agregar")
    public String mostrarFormularioAgregar(Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            model.addAttribute("matrizPermisos", rolService.obtenerMatrizPermisos());
            model.addAttribute("acciones", Accion.values());
            model.addAttribute("targetAction", "/api/rol/agregar");
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        return "Gestion/Agregar/agregarRol";
    }

    @PostMapping("/agregar")
    public String agregarRol(
            @RequestParam("nombre") String nombre,
            @RequestParam(value = "nivelJerarquia", defaultValue = "1") Integer nivelJerarquia,
            @RequestParam(value = "idsPermisos", required = false) Set<Long> idsPermisos,
            RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            RolRequestDTO dto = new RolRequestDTO(nombre, nivelJerarquia, idsPermisos != null ? idsPermisos : Collections.emptySet());
            rolService.guardarRol(usuario.getId(), dto);
            ra.addFlashAttribute("mensaje", "Rol registrado con éxito.");
            return "redirect:/api/rol/consultar";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al crear rol: " + e.getMessage());
            return "redirect:/api/rol/agregar";
        }
    }

    // ==========================================
    // EDITAR
    // ==========================================

    @GetMapping("/editar")
    public String mostrarFormularioEditar(@RequestParam(value = "id", required = false) Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            List<RolEntity> listaRoles = rolService.listarEntidadesRoles(usuario.getId());
            model.addAttribute("rolesDisponibles", listaRoles);
            model.addAttribute("matrizPermisos", rolService.obtenerMatrizPermisos());
            model.addAttribute("acciones", Accion.values());
            model.addAttribute("targetAction", "/api/rol/editar");

            if (id != null) {
                RolEntity rol = rolService.obtenerEntidadPorId(usuario.getId(), id);
                model.addAttribute("rolSeleccionado", rol);
                Set<Long> permisosIds = rol.getPermisos().stream()
                        .map(PermisoEntity::getId)
                        .collect(Collectors.toSet());
                model.addAttribute("rolPermisosIds", permisosIds);
            }
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        return "Gestion/Editar/editarRol";
    }

    @GetMapping("/editar/{id}")
    public String editarRolPorRuta(@PathVariable("id") Long id) {
        return "redirect:/api/rol/editar?id=" + id;
    }

    @PostMapping("/editar")
    public String editarRol(
            @RequestParam("id") Long id,
            @RequestParam("nombre") String nombre,
            @RequestParam("nivelJerarquia") Integer nivelJerarquia,
            @RequestParam(value = "idsPermisos", required = false) Set<Long> idsPermisos,
            RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            RolRequestDTO dto = new RolRequestDTO(nombre, nivelJerarquia, idsPermisos != null ? idsPermisos : Collections.emptySet());
            rolService.editarRol(usuario.getId(), id, dto);
            ra.addFlashAttribute("mensaje", "Rol actualizado exitosamente.");
            return "redirect:/api/rol/consultar";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al actualizar rol: " + e.getMessage());
            return "redirect:/api/rol/editar?id=" + id;
        }
    }

    // ==========================================
    // ELIMINAR
    // ==========================================

    @GetMapping("/eliminar")
    public String mostrarFormularioEliminar(@RequestParam(value = "id", required = false) Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            List<RolResponseDTO> listaRoles = rolService.listarTodosLosRoles(usuario.getId());
            model.addAttribute("rolesDisponibles", listaRoles);
            model.addAttribute("idSeleccionado", id);
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("targetAction", "/api/rol/eliminar");
        return "Gestion/Eliminar/eliminarRol";
    }

    @GetMapping("/eliminar/{id}")
    public String eliminarRolPorRuta(@PathVariable("id") Long id) {
        return "redirect:/api/rol/eliminar?id=" + id;
    }

    @PostMapping("/eliminar")
    public String eliminarRol(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            rolService.eliminarRol(usuario.getId(), id);
            ra.addFlashAttribute("mensaje", "Rol con ID " + id + " eliminado con éxito.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/api/rol/consultar";
    }
}
