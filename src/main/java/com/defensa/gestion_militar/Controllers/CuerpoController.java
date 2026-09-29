package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.CuerpoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuerpoResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.CuerpoService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/api/cuerpo")
public class CuerpoController {

    @Autowired
    private CuerpoService cuerpoService;

    @Autowired
    private UsuariosService usuariosService;

    // ==========================================
    // CONSULTAS
    // ==========================================

    @GetMapping("/consultar")
    public String consultarCuerpos(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir,
            Model model) {
        var pagina = cuerpoService.listarCuerposPaginados(estado, page, 10, sortBy, sortDir);
        model.addAttribute("cuerpos", pagina);
        model.addAttribute("estado", estado);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("urlBase", "/api/cuerpo/consultar");
        return "Gestion/Consultar/consultarCuerpo";
    }

    @PostMapping("/consultar")
    public String obtenerCuerpoPorId(@RequestParam("id") Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            CuerpoResponseDTO cuerpoEncontrado = cuerpoService.obtenerCuerpoPorId(usuario.getId(), id);
            model.addAttribute("cuerpo", cuerpoEncontrado);
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("cuerpos", cuerpoService.listarCuerposPaginados(null, 0, 10, "id", "asc"));
        model.addAttribute("estado", null);
        model.addAttribute("sortBy", "id");
        model.addAttribute("sortDir", "asc");
        model.addAttribute("urlBase", "/api/cuerpo/consultar");
        return "Gestion/Consultar/consultarCuerpo";
    }

    @GetMapping("/reactivar")
    public String reactivarCuerpo(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            cuerpoService.reactivarCuerpo(usuario.getId(), id);
            ra.addFlashAttribute("mensaje", "Cuerpo militar con ID " + id + " reactivado con éxito (Alta lógica).");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al reactivar cuerpo militar: " + e.getMessage());
        }
        return "redirect:/api/cuerpo/consultar";
    }

    // ==========================================
    // AGREGAR
    // ==========================================

    @GetMapping("/agregar")
    public String mostrarFormularioAgregarCuerpo(Model model) {
        model.addAttribute("nuevoCuerpo", new CuerpoRequestDTO());
        model.addAttribute("targetAction", "/api/cuerpo/agregar");
        return "Gestion/Agregar/agregarCuerpo";
    }

    @PostMapping("/agregar")
    public String agregarCuerpo(@ModelAttribute("nuevoCuerpo") CuerpoRequestDTO cuerpoDTO,
            RedirectAttributes redirectAttributes) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            cuerpoService.guardarCuerpo(usuario.getId(), cuerpoDTO);
            redirectAttributes.addFlashAttribute("mensaje", "Cuerpo militar registrado con éxito.");
            return "redirect:/api/cuerpo/consultar";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al registrar: " + e.getMessage());
            return "redirect:/api/cuerpo/agregar";
        }
    }

    // ==========================================
    // EDITAR
    // ==========================================

    @GetMapping("/editar")
    public String mostrarFormularioEditarCuerpo(@RequestParam(value = "id", required = false) Long id, Model model) {
        CuerpoResponseDTO dto = new CuerpoResponseDTO();
        if (id != null) {
            UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
            try {
                dto = cuerpoService.obtenerCuerpoPorId(usuario.getId(), id);
            } catch (Exception e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        model.addAttribute("cuerpoDto", dto);
        model.addAttribute("targetAction", "/api/cuerpo/editar");
        return "Gestion/Editar/editarCuerpo";
    }

    @PostMapping("/editar")
    public String editarCuerpo(
            @RequestParam("id") Long id,
            @RequestParam("denominacionCuerpo") String denominacionCuerpo,
            RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            CuerpoRequestDTO dto = new CuerpoRequestDTO(denominacionCuerpo);
            cuerpoService.editarCuerpo(usuario.getId(), id, dto);
            ra.addFlashAttribute("mensaje", "Cuerpo actualizado con éxito.");
            return "redirect:/api/cuerpo/consultar";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error al actualizar: " + e.getMessage());
            return "redirect:/api/cuerpo/editar?id=" + id;
        }
    }

    // ==========================================
    // ELIMINAR
    // ==========================================

    @GetMapping("/eliminar")
    public String mostrarFormularioEliminarCuerpo(@RequestParam(value = "id", required = false) Long id, Model model) {
        String detalle = null;
        if (id != null) {
            UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
            try {
                CuerpoResponseDTO c = cuerpoService.obtenerCuerpoPorId(usuario.getId(), id);
                detalle = "Cuerpo: " + c.denominacionCuerpo() + " (ID: #" + c.id() + ")";
            } catch (Exception ignored) {}
        }
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/cuerpo/eliminar");
        return "Gestion/Eliminar/eliminarCuerpo";
    }

    @PostMapping("/eliminar")
    public String eliminarCuerpo(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        try {
            cuerpoService.eliminarCuerpo(usuario.getId(), id);
            ra.addFlashAttribute("mensaje", "Cuerpo militar con ID " + id + " dado de baja con éxito (Baja lógica).");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/api/cuerpo/consultar";
    }
}
