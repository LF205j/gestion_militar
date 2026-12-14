package com.defensa.gestion_militar.Controllers.Rest;

import com.defensa.gestion_militar.DTOs.Request.RolRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.PermisoResponseDTO;
import com.defensa.gestion_militar.DTOs.Response.RolResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.RolService;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
public class RolRestController {

    @Autowired
    private RolService rolService;

    @Autowired
    private UsuariosService usuariosService;

    @GetMapping
    public ResponseEntity<Page<RolResponseDTO>> listarRoles(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(rolService.listarRolesPaginados(usuario.getId(), estado, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RolResponseDTO> obtenerRolPorId(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(rolService.obtenerRolPorId(usuario.getId(), id));
    }

    @GetMapping("/permisos")
    public ResponseEntity<List<PermisoResponseDTO>> listarPermisosDisponibles() {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        List<PermisoResponseDTO> permisos = rolService.obtenerMatrizPermisos(usuario.getId()).values().stream()
                .flatMap(mapaAcciones -> mapaAcciones.values().stream())
                .map(p -> new PermisoResponseDTO(
                        p.getId(),
                        p.getNombre(),
                        p.getRecurso() != null ? p.getRecurso().name() : null,
                        p.getAccion() != null ? p.getAccion().name() : null))
                .toList();
        return ResponseEntity.ok(permisos);
    }

    @PostMapping
    public ResponseEntity<RolResponseDTO> crearRol(@Valid @RequestBody RolRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rolService.guardarRol(usuario.getId(), dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RolResponseDTO> editarRol(
            @PathVariable Long id,
            @Valid @RequestBody RolRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(rolService.editarRol(usuario.getId(), id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<RolResponseDTO> eliminarRol(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(rolService.eliminarRol(usuario.getId(), id));
    }

    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<RolResponseDTO> reactivarRol(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(rolService.reactivarRol(usuario.getId(), id));
    }
}
