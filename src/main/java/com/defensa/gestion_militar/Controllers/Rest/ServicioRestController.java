package com.defensa.gestion_militar.Controllers.Rest;

import com.defensa.gestion_militar.DTOs.Request.ServiciosRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.ServiciosResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.ServicioService;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/servicios")
public class ServicioRestController {

    @Autowired
    private ServicioService servicioService;

    @Autowired
    private UsuariosService usuariosService;

    @GetMapping
    public ResponseEntity<Page<ServiciosResponseDTO>> listarServicios(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(servicioService.listarServiciosPaginados(estado, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServiciosResponseDTO> obtenerServicioPorId(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(servicioService.obtenerServicioPorId(usuario.getId(), id));
    }

    @PostMapping
    public ResponseEntity<ServiciosResponseDTO> crearServicio(@Valid @RequestBody ServiciosRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(servicioService.guardarServicio(usuario.getId(), dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServiciosResponseDTO> editarServicio(
            @PathVariable Long id,
            @Valid @RequestBody ServiciosRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(servicioService.editarServicio(usuario.getId(), id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ServiciosResponseDTO> eliminarServicio(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(servicioService.eliminarServicio(usuario.getId(), id));
    }

    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<ServiciosResponseDTO> reactivarServicio(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(servicioService.reactivarServicio(usuario.getId(), id));
    }
}
