package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.AsignacionRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.AsignacionService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/api/asignacion")
public class AsignacionController {

    @Autowired
    private AsignacionService asignacionService;

    @Autowired
    private UsuariosService usuariosService;

    // ==========================================
    // ASIGNACIONES POR RECURSO
    // ==========================================

    @GetMapping("/asignar/cuartel")
    public String paginaAsignarCuartel(Model model) {
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("targetAction", "/api/asignacion/asignar/cuartel");
        return "Gestion/Asignar/asignarCuartel";
    }

    @PostMapping("/asignar/cuartel")
    public String guardarCuartel(
            @RequestParam("usuarioId") Long usuarioId,
            @RequestParam("idCuartel") Long idCuartel,
            RedirectAttributes ra) {
        try {
            UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
            asignacionService.AsignarCuartel(ejecutor.getId(), usuarioId, idCuartel);
            String txt = "Asignación exitosa: El usuario (ID: " + usuarioId + ") ha sido asignado al cuartel (ID: " + idCuartel + ").";
            ra.addFlashAttribute("mensaje", txt);
            ra.addFlashAttribute("mensajeExito", txt);
        } catch (Exception e) {
            String err = "Error de asignación: " + e.getMessage();
            ra.addFlashAttribute("error", err);
            ra.addFlashAttribute("mensajeError", err);
        }
        return "redirect:/api/asignacion/asignar/cuartel";
    }

    @GetMapping("/asignar/compania")
    public String paginaAsignarCompania(Model model) {
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("targetAction", "/api/asignacion/asignar/compania");
        return "Gestion/Asignar/asignarCompania";
    }

    @PostMapping("/asignar/compania")
    public String guardarCompania(
            @RequestParam("usuarioId") Long usuarioId,
            @RequestParam("idCompania") Long idCompania,
            RedirectAttributes ra) {
        try {
            UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
            asignacionService.AsignarCompania(ejecutor.getId(), usuarioId, idCompania);
            String txt = "Asignación exitosa: El usuario (ID: " + usuarioId + ") ha sido asignado a la compañía (ID: " + idCompania + ").";
            ra.addFlashAttribute("mensaje", txt);
            ra.addFlashAttribute("mensajeExito", txt);
        } catch (Exception e) {
            String err = "Error de asignación: " + e.getMessage();
            ra.addFlashAttribute("error", err);
            ra.addFlashAttribute("mensajeError", err);
        }
        return "redirect:/api/asignacion/asignar/compania";
    }

    @GetMapping("/asignar/cuerpo")
    public String paginaAsignarCuerpo(Model model) {
        model.addAttribute("targetAction", "/api/asignacion/asignar/cuerpo");
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        return "Gestion/Asignar/asignarCuerpo";
    }

    @PostMapping("/asignar/cuerpo")
    public String guardarCuerpo(
            @RequestParam("usuarioId") Long usuarioId,
            @RequestParam("idCuerpo") Long idCuerpo,
            RedirectAttributes ra) {
        try {
            UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
            asignacionService.AsignarCuerpo(ejecutor.getId(), usuarioId, idCuerpo);
            String txt = "Asignación exitosa: El usuario (ID: " + usuarioId + ") ha sido asignado al cuerpo (ID: " + idCuerpo + ").";
            ra.addFlashAttribute("mensaje", txt);
            ra.addFlashAttribute("mensajeExito", txt);
        } catch (Exception e) {
            String err = "Error de asignación: " + e.getMessage();
            ra.addFlashAttribute("error", err);
            ra.addFlashAttribute("mensajeError", err);
        }
        return "redirect:/api/asignacion/asignar/cuerpo";
    }

    @GetMapping("/asignar/servicio")
    public String paginaAsignarServicio(Model model) {
        model.addAttribute("targetAction", "/api/asignacion/asignar/servicio");
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        return "Gestion/Asignar/asignarServicio";
    }

    @PostMapping("/asignar/servicio")
    public String guardarServicio(
            @RequestParam("usuarioId") Long usuarioId,
            @RequestParam("idServicio") Long idServicio,
            RedirectAttributes ra) {
        try {
            UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
            asignacionService.AsignarServicio(ejecutor.getId(), usuarioId, idServicio);
            String txt = "Asignación exitosa: El servicio (ID: " + idServicio + ") ha sido asignado al usuario (ID: " + usuarioId + ").";
            ra.addFlashAttribute("mensaje", txt);
            ra.addFlashAttribute("mensajeExito", txt);
        } catch (Exception e) {
            String err = "Error de asignación: " + e.getMessage();
            ra.addFlashAttribute("error", err);
            ra.addFlashAttribute("mensajeError", err);
        }
        return "redirect:/api/asignacion/asignar/servicio";
    }

    // ==========================================
    // CONSULTA MULTIPLE DE ASIGNACIONES
    // ==========================================

    @GetMapping("/consultar")
    public String paginaConsultaMultiple(Model model) {
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("usuariosAsignados", null);
        return "Gestion/Consultar/consultarAsignacion";
    }

    @PostMapping("/consultar")
    public String procesarConsulta(
            @RequestParam(value = "idCuartel", required = false) Long idCuartel,
            @RequestParam(value = "idCompania", required = false) Long idCompania,
            @RequestParam(value = "idCuerpo", required = false) Long idCuerpo,
            @RequestParam(value = "idServicio", required = false) Long idServicio,
            Model model) {
        List<UsuarioResponseDTO> resultados = new ArrayList<>();
        String criterio = "";

        if (idCuartel != null) {
            resultados = usuariosService.obtenerUsuariosPorCuartel(idCuartel);
            criterio = "Cuartel ID: " + idCuartel;
        } else if (idCompania != null) {
            resultados = usuariosService.obtenerUsuariosPorCompania(idCompania);
            criterio = "Compañía ID: " + idCompania;
        } else if (idCuerpo != null) {
            resultados = usuariosService.obtenerUsuariosPorCuerpo(idCuerpo);
            criterio = "Cuerpo ID: " + idCuerpo;
        } else if (idServicio != null) {
            resultados = usuariosService.obtenerUsuariosPorServicio(idServicio);
            criterio = "Servicio ID: " + idServicio;
        }

        model.addAttribute("usuariosAsignados", resultados);
        model.addAttribute("criterio", criterio);
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());

        return "Gestion/Consultar/consultarAsignacion";
    }

    // ==========================================
    // REASIGNACION
    // ==========================================

    @GetMapping("/reasignar")
    public String paginaReasignar(Model model) {
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("targetAction", "/api/asignacion/reasignar");
        return "Gestion/Asignar/reasignarAsignaciones";
    }

    @PostMapping("/reasignar")
    public String ejecutarReasignacion(
            @RequestParam(value = "idCuartel", required = false) Long idCuartel,
            @RequestParam(value = "idCompania", required = false) Long idCompania,
            @RequestParam(value = "idCuerpo", required = false) Long idCuerpo,
            @RequestParam("idDestino") Long idDestino,
            RedirectAttributes ra) {

        try {
            if (idCuartel != null) {
                asignacionService.ReasignarCuartel(idDestino, idCuartel);
                ra.addFlashAttribute("mensajeExito", "¡Éxito! El personal del Cuartel ha sido trasladado.");
            } else if (idCompania != null) {
                asignacionService.ReasignarCompania(idDestino, idCompania);
                ra.addFlashAttribute("mensajeExito", "¡Éxito! El personal de la Compañía ha sido trasladado.");
            } else if (idCuerpo != null) {
                asignacionService.ReasignarCuerpo(idDestino, idCuerpo);
                ra.addFlashAttribute("mensajeExito", "¡Éxito! El personal del Cuerpo ha sido trasladado.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("mensajeError", "Error en el proceso: " + e.getMessage());
        }

        return "redirect:/api/asignacion/reasignar";
    }
}
