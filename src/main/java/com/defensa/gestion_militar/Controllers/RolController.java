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
    public String consultarRoles(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir,
            Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        var roles = rolService.listarRolesPaginados(usuario.getId(), estado, page, 10, sortBy, sortDir);
        model.addAttribute("roles", roles);
        model.addAttribute("estado", estado);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("urlBase", "/api/rol/consultar");
        model.addAttribute("targetAction", "/api/rol/consultar");
        model.addAttribute("rolDto", new RolResponseDTO());
        return "Gestion/Consultar/consultarRol";
    }

    @PostMapping("/consultar")
    public String consultarRolPorId(@RequestParam("id") Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        RolResponseDTO rol = rolService.obtenerRolPorId(usuario.getId(), id);
        model.addAttribute("rolEncontrado", rol);
        model.addAttribute("roles", rolService.listarRolesPaginados(usuario.getId(), null, 0, 10, "id", "asc"));
        model.addAttribute("estado", null);
        model.addAttribute("sortBy", "id");
        model.addAttribute("sortDir", "asc");
        model.addAttribute("urlBase", "/api/rol/consultar");
        model.addAttribute("targetAction", "/api/rol/consultar");
        model.addAttribute("rolDto", new RolResponseDTO(id, null, null, List.of(), true));
        return "Gestion/Consultar/consultarRol";
    }

    @GetMapping("/reactivar/{id}")
    public String reactivarRolPorRuta(@PathVariable("id") Long id, RedirectAttributes ra) {
        return reactivarRol(id, ra);
    }

    @GetMapping("/reactivar")
    public String reactivarRol(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        rolService.reactivarRol(usuario.getId(), id);
        ra.addFlashAttribute("mensaje", "Rol con ID " + id + " reactivado con éxito (Alta lógica).");
        return "redirect:/api/rol/consultar";
    }

    // ==========================================
    // AGREGAR
    // ==========================================

    @GetMapping("/agregar")
    public String mostrarFormularioAgregar(Model model) {
        model.addAttribute("matrizPermisos", rolService.obtenerMatrizPermisos());
        model.addAttribute("acciones", Accion.values());
        model.addAttribute("targetAction", "/api/rol/agregar");
        return "Gestion/Agregar/agregarRol";
    }

    @PostMapping("/agregar")
    public String agregarRol(
            @RequestParam("nombre") String nombre,
            @RequestParam(value = "nivelJerarquia", defaultValue = "1") Integer nivelJerarquia,
            @RequestParam(value = "idsPermisos", required = false) Set<Long> idsPermisos,
            RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        RolRequestDTO dto = new RolRequestDTO(nombre, nivelJerarquia,
                idsPermisos != null ? idsPermisos : Collections.emptySet());
        rolService.guardarRol(usuario.getId(), dto);
        ra.addFlashAttribute("mensaje", "Rol registrado con éxito.");
        return "redirect:/api/rol/consultar";
    }

    // ==========================================
    // EDITAR
    // ==========================================

    @GetMapping("/editar")
    public String mostrarFormularioEditar(@RequestParam(value = "id", required = false) Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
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
        RolRequestDTO dto = new RolRequestDTO(nombre, nivelJerarquia,
                idsPermisos != null ? idsPermisos : Collections.emptySet());
        rolService.editarRol(usuario.getId(), id, dto);
        ra.addFlashAttribute("mensaje", "Rol actualizado exitosamente.");
        return "redirect:/api/rol/consultar";
    }

    // ==========================================
    // ELIMINAR
    // ==========================================

    @GetMapping("/eliminar")
    public String mostrarFormularioEliminar(@RequestParam(value = "id", required = false) Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        List<RolResponseDTO> listaRoles = rolService.listarTodosLosRoles(usuario.getId());
        model.addAttribute("rolesDisponibles", listaRoles);
        model.addAttribute("idSeleccionado", id);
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
        rolService.eliminarRol(usuario.getId(), id);
        ra.addFlashAttribute("mensaje", "Rol con ID " + id + " dado de baja con éxito (Baja lógica).");
        return "redirect:/api/rol/consultar";
    }
}
