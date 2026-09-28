package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Response.ServicioHistorialDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.RealizarServicioService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/api/home")
public class HomeController {

    @Autowired
    private UsuariosService usuariosService;

    @Autowired
    private RealizarServicioService realizarServicioService;

    @GetMapping("/{id}")
    public String verDatos(@PathVariable Long id, Model model) {
        UsuarioEntity usuarioAdmin = usuariosService.obtenerUsuarioLogueado();
        UsuarioResponseDTO usuario = usuariosService.obtenerUserPorId(usuarioAdmin.getId(), id);

        List<ServicioHistorialDTO> serviciosList = realizarServicioService.obtenerTodosLosServiciosPorId(id)
                .stream()
                .map(rs -> new ServicioHistorialDTO(
                        rs.getId(),
                        (rs.getServicio() != null ? rs.getServicio().getNombre_servicio() : "Servicio general"),
                        rs.isRealizado(),
                        rs.getFechaRealizacion()))
                .toList();

        model.addAttribute("usuario", usuario);
        model.addAttribute("servicios", serviciosList);
        return "home";
    }

    @PostMapping("/servicio/completar/{id}")
    public String completarServicio(@PathVariable Long id, @RequestParam Long usuarioId) {
        realizarServicioService.marcarComoRealizado(id);
        return "redirect:/api/home/" + usuarioId;
    }

    @GetMapping("")
    public String inicio() {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return "redirect:/api/home/" + usuario.getId();
    }
}
