package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Response.MenuCategoriaDTO;
import com.defensa.gestion_militar.Services.NavbarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice(annotations = Controller.class)
public class GlobalNavbarAdvice {

    @Autowired
    private NavbarService navbarService;

    @ModelAttribute("menuNavbar")
    public List<MenuCategoriaDTO> agregarMenuNavbar() {
        return navbarService.obtenerMenu();
    }
}
