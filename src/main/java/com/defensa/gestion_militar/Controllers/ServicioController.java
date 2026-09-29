package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.ServiciosRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.ServiciosResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.ServicioService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/api/servicio")
public class ServicioController {

    @Autowired
    private ServicioService servicioService;

    @Autowired
    private UsuariosService usuariosService;

    // ==========================================
    // CONSULTAS
    // ==========================================

    @GetMapping("/consultar")
    public String consultarServicios(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir,
            Model model) {
        var pagina = servicioService.listarServiciosPaginados(estado, page, 10, sortBy, sortDir);
        model.addAttribute("servicios", pagina);
        model.addAttribute("estado", estado);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("urlBase", "/api/servicio/consultar");
        return "Gestion/Consultar/consultarServicio";
    }

    @PostMapping("/consultar")
    public String obtenerServicioPorId(@RequestParam("id") Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            ServiciosResponseDTO servicioEncontrado = servicioService.obtenerServicioPorId(usuario.getId(), id);
            model.addAttribute("servicio", servicioEncontrado);
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("servicios", servicioService.listarServiciosPaginados(null, 0, 10, "id", "asc"));
        model.addAttribute("estado", null);
        model.addAttribute("sortBy", "id");
        model.addAttribute("sortDir", "asc");
        model.addAttribute("urlBase", "/api/servicio/consultar");
        return "Gestion/Consultar/consultarServicio";
    }

    @GetMapping("/reactivar")
    public String reactivarServicio(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            servicioService.reactivarServicio(usuario.getId(), id);
            ra.addFlashAttribute("mensaje", "Servicio con ID " + id + " reactivado con éxito (Alta lógica).");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al reactivar servicio: " + e.getMessage());
        }
        return "redirect:/api/servicio/consultar";
    }

    // ==========================================
    // AGREGAR
    // ==========================================

    @GetMapping("/agregar")
    public String mostrarFormularioServicio(Model model) {
        model.addAttribute("nuevoServicio", new ServiciosRequestDTO());
        model.addAttribute("targetAction", "/api/servicio/agregar");
        return "Gestion/Agregar/agregarServicio";
    }

    @PostMapping("/agregar")
    public String guardarServicio(
            @RequestParam("nombre_servicio") String nombreServicio,
            @RequestParam("descripcion_servicio") String descripcionServicio,
            @RequestParam("rango") Integer rango,
            RedirectAttributes redirectAttributes) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            ServiciosRequestDTO dto = new ServiciosRequestDTO(nombreServicio, descripcionServicio, rango);
            servicioService.guardarServicio(usuario.getId(), dto);
            redirectAttributes.addFlashAttribute("mensaje", "Servicio registrado con éxito.");
            return "redirect:/api/servicio/consultar";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al registrar: " + e.getMessage());
            return "redirect:/api/servicio/agregar";
        }
    }

    // ==========================================
    // EDITAR
    // ==========================================

    @GetMapping("/editar")
    public String mostrarFormularioEditarServicio(@RequestParam(value = "id", required = false) Long id, Model model) {
        ServiciosResponseDTO dto = new ServiciosResponseDTO();
        if (id != null) {
            UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
            try {
                dto = servicioService.obtenerServicioPorId(usuario.getId(), id);
            } catch (Exception e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        model.addAttribute("servicioDto", dto);
        model.addAttribute("targetAction", "/api/servicio/editar");
        return "Gestion/Editar/editarServicio";
    }

    @PostMapping("/editar")
    public String editarServicio(
            @RequestParam("id") Long id,
            @RequestParam("nombre_servicio") String nombreServicio,
            @RequestParam("descripcion_servicio") String descripcionServicio,
            @RequestParam("rango") Integer rango,
            RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            ServiciosRequestDTO dto = new ServiciosRequestDTO(nombreServicio, descripcionServicio, rango);
            servicioService.editarServicio(usuario.getId(), id, dto);
            ra.addFlashAttribute("mensaje", "Servicio actualizado con éxito.");
            return "redirect:/api/servicio/consultar";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al actualizar: " + e.getMessage());
            return "redirect:/api/servicio/editar?id=" + id;
        }
    }

    // ==========================================
    // ELIMINAR
    // ==========================================

    @GetMapping("/eliminar")
    public String mostrarFormularioEliminarServicio(@RequestParam(value = "id", required = false) Long id, Model model) {
        String detalle = null;
        if (id != null) {
            UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
            try {
                ServiciosResponseDTO s = servicioService.obtenerServicioPorId(usuario.getId(), id);
                detalle = "Servicio: " + s.nombreServicio() + " (ID: #" + s.id() + ")";
            } catch (Exception ignored) {}
        }
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/servicio/eliminar");
        return "Gestion/Eliminar/eliminarServicio";
    }

    @PostMapping("/eliminar")
    public String eliminarServicio(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            servicioService.eliminarServicio(usuario.getId(), id);
            ra.addFlashAttribute("mensaje", "Servicio con ID " + id + " dado de baja con éxito (Baja lógica).");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/api/servicio/consultar";
    }
}
