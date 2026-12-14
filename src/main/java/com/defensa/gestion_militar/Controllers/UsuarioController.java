package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.UsuarioRegistradoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.RolService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/api/usuario")
public class UsuarioController {

    @Autowired
    private UsuariosService usuariosService;

    @Autowired
    private RolService rolService;

    // ==========================================
    // CONSULTAR
    // ==========================================

    @GetMapping("/consultar")
    public String consultarUsuarios() {
        // Esqueleto HTML (CSR): la tabla y paginación cargan JSON vía
        // fetch('/api/v1/usuarios')
        return "Gestion/Consultar/consultarUsuario";
    }

    @PostMapping("/consultar")
    public String obtenerUsuarioPorId(@RequestParam("id") Long id, Model model) {
        UsuarioEntity usuarioAdmin = usuariosService.obtenerUsuarioLogueado();
        UsuarioResponseDTO usuarioEncontrado = usuariosService.obtenerUserPorId(usuarioAdmin.getId(), id);
        model.addAttribute("usuario", usuarioEncontrado);
        model.addAttribute("usuarios", usuariosService.listarUsuariosPaginados(null, 0, 10, "id", "asc"));
        model.addAttribute("estado", null);
        model.addAttribute("sortBy", "id");
        model.addAttribute("sortDir", "asc");
        model.addAttribute("urlBase", "/api/usuario/consultar");
        return "Gestion/Consultar/consultarUsuario";
    }

    @GetMapping("/reactivar")
    public String reactivarUsuario(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        usuariosService.reactivarUsuario(usuarioLogueado.getId(), id);
        ra.addFlashAttribute("mensaje", "Efectivo con ID " + id + " reactivado con éxito (Alta lógica).");
        return "redirect:/api/usuario/consultar";
    }

    // ==========================================
    // AGREGAR
    // ==========================================

    @GetMapping("/agregar")
    public String mostrarFormularioRegistro(Model model) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        model.addAttribute("rolesDisponibles", rolService.listarRolesActivos(usuarioLogueado.getId()));
        model.addAttribute("targetAction", "/api/usuario/agregar");
        model.addAttribute("usuarioDto", new UsuarioRegistradoRequestDTO());
        return "Gestion/Agregar/agregarUsuario";
    }

    @PostMapping("/agregar")
    public String guardarNuevoUsuario(@ModelAttribute("usuarioDto") UsuarioRegistradoRequestDTO dto,
            RedirectAttributes ra) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        usuariosService.guardarUsuario(usuarioLogueado.getId(), dto);
        ra.addFlashAttribute("mensaje", "Usuario registrado correctamente.");
        return "redirect:/api/usuario/consultar";
    }

    // ==========================================
    // EDITAR
    // ==========================================

    @GetMapping("/editar")
    public String mostrarFormularioEditarUsuario(@RequestParam(value = "id", required = false) Long id, Model model) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        UsuarioResponseDTO dto = new UsuarioResponseDTO();
        if (id != null) {
            dto = usuariosService.obtenerUserPorId(usuarioLogueado.getId(), id);
        }
        model.addAttribute("rolesDisponibles", rolService.listarRolesActivos(usuarioLogueado.getId()));
        model.addAttribute("usuarioDto", dto);
        model.addAttribute("targetAction", "/api/usuario/editar");
        return "Gestion/Editar/editarUsuario";
    }

    @PostMapping("/editar")
    public String editarUsuario(
            @RequestParam("id") Long id,
            @RequestParam("nombre") String nombre,
            @RequestParam("apellido") String apellido,
            @RequestParam("email") String email,
            @RequestParam("tipoUsuario") String tipoUsuario,
            @RequestParam(value = "nuevaPass", required = false) String nuevaPass,
            RedirectAttributes ra) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        UsuarioRegistradoRequestDTO dto = new UsuarioRegistradoRequestDTO(
                nombre, apellido, email, "", tipoUsuario, null, null, null);
        usuariosService.editarUsuario(usuarioLogueado.getId(), id, dto, nuevaPass);
        ra.addFlashAttribute("mensaje", "Usuario con ID " + id + " actualizado con éxito.");
        return "redirect:/api/usuario/consultar";
    }

    // ==========================================
    // ELIMINAR
    // ==========================================

    @GetMapping("/eliminar")
    public String mostrarFormularioEliminarUsuario(@RequestParam(value = "id", required = false) Long id, Model model) {
        String detalle = null;
        if (id != null) {
            UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
            UsuarioResponseDTO u = usuariosService.obtenerUserPorId(usuarioLogueado.getId(), id);
            if (u != null) {
                detalle = u.nombre() + " " + u.apellido() + " (" + u.email() + ") - Rango: " + u.tipoUsuario();
            }
        }
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/usuario/eliminar");
        return "Gestion/Eliminar/eliminarUsuario";
    }

    @PostMapping("/eliminar")
    public String eliminarUsuario(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        usuariosService.eliminarUsuario(usuarioLogueado.getId(), id);
        ra.addFlashAttribute("mensaje", "Efectivo con ID " + id + " dado de baja con éxito (Baja lógica).");
        return "redirect:/api/usuario/consultar";
    }
}
