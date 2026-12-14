package com.defensa.gestion_militar.Controllers.Rest;

import com.defensa.gestion_militar.DTOs.Response.HomeResponseDTO;
import com.defensa.gestion_militar.DTOs.Response.ServicioHistorialDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.RealizarServicioService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/home")
public class HomeRestController {

    @Autowired
    private UsuariosService usuariosService;

    @Autowired
    private RealizarServicioService realizarServicioService;

    @GetMapping
    public ResponseEntity<HomeResponseDTO> inicio() {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        return verDatos(usuarioLogueado.getId());
    }

    @GetMapping("/{id}")
    public ResponseEntity<HomeResponseDTO> verDatos(@PathVariable Long id) {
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

        return ResponseEntity.ok(new HomeResponseDTO(usuario, serviciosList));
    }

    @PatchMapping("/servicios/{id}/completar")
    public ResponseEntity<ServicioHistorialDTO> completarServicio(@PathVariable Long id) {
        return ResponseEntity.ok(realizarServicioService.marcarComoRealizado(id));
    }
}
