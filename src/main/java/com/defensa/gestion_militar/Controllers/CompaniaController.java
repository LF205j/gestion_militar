package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.CompaniaRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CompaniaResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.CompaniaService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/api/compania")
public class CompaniaController {

    @Autowired
    private CompaniaService companiaService;

    @Autowired
    private UsuariosService usuariosService;

    // ==========================================
    // CONSULTAS
    // ==========================================

    @GetMapping("/consultar")
    public String consultarCompanias(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir,
            Model model) {
        var pagina = companiaService.listarCompaniasPaginadas(estado, page, 10, sortBy, sortDir);
        model.addAttribute("companias", pagina);
        model.addAttribute("estado", estado);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("urlBase", "/api/compania/consultar");
        return "Gestion/Consultar/consultarCompania";
    }

    @PostMapping("/consultar")
    public String obtenerCompaniaPorId(@RequestParam("id") Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        CompaniaResponseDTO companiaEncontrada = companiaService.obtenerCompaniaPorId(usuario.getId(), id);
        model.addAttribute("compania", companiaEncontrada);
        model.addAttribute("companias", companiaService.listarCompaniasPaginadas(null, 0, 10, "id", "asc"));
        model.addAttribute("estado", null);
        model.addAttribute("sortBy", "id");
        model.addAttribute("sortDir", "asc");
        model.addAttribute("urlBase", "/api/compania/consultar");
        return "Gestion/Consultar/consultarCompania";
    }

    @GetMapping("/reactivar")
    public String reactivarCompania(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        companiaService.reactivarCompania(usuario.getId(), id);
        ra.addFlashAttribute("mensaje", "Compañía con ID " + id + " reactivada con éxito (Alta lógica).");
        return "redirect:/api/compania/consultar";
    }

    // ==========================================
    // AGREGAR
    // ==========================================

    @GetMapping("/agregar")
    public String mostrarFormularioAgregarCompania(Model model) {
        model.addAttribute("nuevaCompania", new CompaniaRequestDTO());
        model.addAttribute("targetAction", "/api/compania/agregar");
        return "Gestion/Agregar/agregarCompania";
    }

    @PostMapping("/agregar")
    public String agregarCompania(@ModelAttribute("nuevaCompania") CompaniaRequestDTO companiaDTO,
            RedirectAttributes redirectAttributes) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        companiaService.guardarCompania(usuario.getId(), companiaDTO);
        redirectAttributes.addFlashAttribute("mensaje", "Compañía militar registrada con éxito.");
        return "redirect:/api/compania/consultar";
    }

    // ==========================================
    // EDITAR
    // ==========================================

    @GetMapping("/editar")
    public String mostrarFormularioEditarCompania(@RequestParam(value = "id", required = false) Long id, Model model) {
        CompaniaResponseDTO dto = new CompaniaResponseDTO();
        if (id != null) {
            UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
            dto = companiaService.obtenerCompaniaPorId(usuario.getId(), id);
        }
        model.addAttribute("companiaDto", dto);
        model.addAttribute("targetAction", "/api/compania/editar");
        return "Gestion/Editar/editarCompania";
    }

    @PostMapping("/editar")
    public String editarCompania(
            @RequestParam("id") Long id,
            @RequestParam("actividadPrincipal") String actividadPrincipal,
            RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        CompaniaRequestDTO dto = new CompaniaRequestDTO(actividadPrincipal);
        companiaService.editarCompania(usuario.getId(), id, dto);
        ra.addFlashAttribute("mensaje", "Compañía actualizada con éxito.");
        return "redirect:/api/compania/consultar";
    }

    // ==========================================
    // ELIMINAR
    // ==========================================

    @GetMapping("/eliminar")
    public String mostrarFormularioEliminarCompania(@RequestParam(value = "id", required = false) Long id, Model model) {
        String detalle = null;
        if (id != null) {
            UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
            CompaniaResponseDTO c = companiaService.obtenerCompaniaPorId(usuario.getId(), id);
            detalle = "Compañía: " + c.actividadPrincipal() + " (ID: #" + c.id() + ")";
        }
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/compania/eliminar");
        return "Gestion/Eliminar/eliminarCompania";
    }

    @PostMapping("/eliminar")
    public String eliminarCompania(@RequestParam("id") Long id, RedirectAttributes ra) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        companiaService.eliminarCompania(usuario.getId(), id);
        ra.addFlashAttribute("mensaje", "Compañía con ID " + id + " dada de baja con éxito (Baja lógica).");
        return "redirect:/api/compania/consultar";
    }
}
