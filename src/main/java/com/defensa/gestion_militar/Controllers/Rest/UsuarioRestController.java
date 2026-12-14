package com.defensa.gestion_militar.Controllers.Rest;

import com.defensa.gestion_militar.DTOs.Request.UsuarioRegistradoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioRestController {

    @Autowired
    private UsuariosService usuariosService;

    @GetMapping
    public ResponseEntity<Page<UsuarioResponseDTO>> listarUsuarios(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(usuariosService.listarUsuariosPaginados(estado, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponseDTO> obtenerUsuarioPorId(@PathVariable Long id) {
        UsuarioEntity usuarioAdmin = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(usuariosService.obtenerUserPorId(usuarioAdmin.getId(), id));
    }

    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> crearUsuario(@Valid @RequestBody UsuarioRegistradoRequestDTO dto) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(usuariosService.guardarUsuario(usuarioLogueado.getId(), dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponseDTO> editarUsuario(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioRegistradoRequestDTO dto) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(usuariosService.editarUsuario(usuarioLogueado.getId(), id, dto, dto.contrasenia()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<UsuarioResponseDTO> eliminarUsuario(@PathVariable Long id) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(usuariosService.eliminarUsuario(usuarioLogueado.getId(), id));
    }

    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<UsuarioResponseDTO> reactivarUsuario(@PathVariable Long id) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(usuariosService.reactivarUsuario(usuarioLogueado.getId(), id));
    }
}
