package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.CuartelRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuartelResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.CuartelService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/api/cuartel")
public class CuartelController {

    @Autowired
    private CuartelService cuartelService;

    @Autowired
    private UsuariosService usuariosService;

    // ==========================================
    // CONSULTAR
    // ==========================================

    @GetMapping("/consultar")
    public String consultarCuarteles(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir,
            Model model) {
        var pagina = cuartelService.listarCuartelesPaginados(estado, page, 10, sortBy, sortDir);
        model.addAttribute("cuarteles", pagina);
        model.addAttribute("estado", estado);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("urlBase", "/api/cuartel/consultar");
        return "Gestion/Consultar/consultarCuartel";
    }

    @PostMapping("/consultar")
    public String obtenerCuartelPorId(@RequestParam("id") Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            CuartelResponseDTO cuartelEncontrado = cuartelService.obtenerCuartelPorId(usuario.getId(), id);
            model.addAttribute("cuartel", cuartelEncontrado);
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("cuarteles", cuartelService.listarCuartelesPaginados(null, 0, 10, "id", "asc"));
        model.addAttribute("estado", null);
        model.addAttribute("sortBy", "id");
        model.addAttribute("sortDir", "asc");
        model.addAttribute("urlBase", "/api/cuartel/consultar");
        return "Gestion/Consultar/consultarCuartel";
    }

    @GetMapping("/reactivar")
    public String reactivarCuartel(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            cuartelService.reactivarCuartel(usuario.getId(), id);
            ra.addFlashAttribute("mensaje", "Cuartel con ID " + id + " reactivado con éxito (Alta lógica).");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al reactivar cuartel: " + e.getMessage());
        }
        return "redirect:/api/cuartel/consultar";
    }

    // ==========================================
    // AGREGAR
    // ==========================================

    @GetMapping("/agregar")
    public String mostrarFormularioAgregarCuartel(Model model) {
        model.addAttribute("nuevoCuartel", new CuartelRequestDTO());
        model.addAttribute("targetAction", "/api/cuartel/agregar");
        return "Gestion/Agregar/agregarCuartel";
    }

    @PostMapping("/agregar")
    public String agregarCuartel(@ModelAttribute("nuevoCuartel") CuartelRequestDTO cuartelDTO,
            RedirectAttributes redirectAttributes) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            cuartelService.guardarCuartel(usuario.getId(), cuartelDTO);
            redirectAttributes.addFlashAttribute("mensaje", "Cuartel militar registrado con éxito.");
            return "redirect:/api/cuartel/consultar";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al registrar: " + e.getMessage());
            return "redirect:/api/cuartel/agregar";
        }
    }

    // ==========================================
    // EDITAR
    // ==========================================

    @GetMapping("/editar")
    public String mostrarFormularioEditarCuartel(@RequestParam(value = "id", required = false) Long id, Model model) {
        CuartelResponseDTO dto = new CuartelResponseDTO();
        if (id != null) {
            UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
            try {
                dto = cuartelService.obtenerCuartelPorId(usuario.getId(), id);
            } catch (Exception e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        model.addAttribute("cuartelDto", dto);
        model.addAttribute("targetAction", "/api/cuartel/editar");
        return "Gestion/Editar/editarCuartel";
    }

    @PostMapping("/editar")
    public String editarCuartel(
            @RequestParam("id") Long id,
            @RequestParam("nombreCuartel") String nombreCuartel,
            @RequestParam("ubicacion") String ubicacion,
            RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            CuartelRequestDTO dto = new CuartelRequestDTO(nombreCuartel, ubicacion);
            cuartelService.editarCuartel(usuario.getId(), id, dto);
            ra.addFlashAttribute("mensaje", "Cuartel actualizado con éxito.");
            return "redirect:/api/cuartel/consultar";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al actualizar: " + e.getMessage());
            return "redirect:/api/cuartel/editar?id=" + id;
        }
    }

    // ==========================================
    // ELIMINAR
    // ==========================================

    @GetMapping("/eliminar")
    public String mostrarFormularioEliminarCuartel(@RequestParam(value = "id", required = false) Long id, Model model) {
        String detalle = null;
        if (id != null) {
            UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
            try {
                CuartelResponseDTO c = cuartelService.obtenerCuartelPorId(usuario.getId(), id);
                detalle = "Cuartel: " + c.nombreCuartel() + " (ID: #" + c.id() + ")";
            } catch (Exception ignored) {}
        }
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/cuartel/eliminar");
        return "Gestion/Eliminar/eliminarCuartel";
    }

    @PostMapping("/eliminar")
    public String eliminarCuartel(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            cuartelService.eliminarCuartel(usuario.getId(), id);
            ra.addFlashAttribute("mensaje", "Cuartel con ID " + id + " dado de baja con éxito (Baja lógica).");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/api/cuartel/consultar";
    }
}
