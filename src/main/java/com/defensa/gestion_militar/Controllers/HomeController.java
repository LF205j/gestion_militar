package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.RealizarServicioService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/api/home")
public class HomeController {

    @Autowired
    private UsuariosService usuariosService;

    @Autowired
    private RealizarServicioService realizarServicioService;

    @GetMapping("/{id}")
    public String verDatos(@PathVariable Long id, Model model) {
        // Esqueleto HTML (CSR): los datos del usuario y sus servicios se cargan en JSON vía fetch('/api/v1/home/{id}')
        model.addAttribute("usuarioId", id);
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
