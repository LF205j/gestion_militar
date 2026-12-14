package com.defensa.gestion_militar.Controllers.Rest;

import com.defensa.gestion_militar.DTOs.Request.CuerpoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuerpoResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.CuerpoService;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cuerpos")
public class CuerpoRestController {

    @Autowired
    private CuerpoService cuerpoService;

    @Autowired
    private UsuariosService usuariosService;

    @GetMapping
    public ResponseEntity<Page<CuerpoResponseDTO>> listarCuerpos(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(cuerpoService.listarCuerposPaginados(estado, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CuerpoResponseDTO> obtenerCuerpoPorId(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(cuerpoService.obtenerCuerpoPorId(usuario.getId(), id));
    }

    @PostMapping
    public ResponseEntity<CuerpoResponseDTO> crearCuerpo(@Valid @RequestBody CuerpoRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cuerpoService.guardarCuerpo(usuario.getId(), dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CuerpoResponseDTO> editarCuerpo(
            @PathVariable Long id,
            @Valid @RequestBody CuerpoRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(cuerpoService.editarCuerpo(usuario.getId(), id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<CuerpoResponseDTO> eliminarCuerpo(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(cuerpoService.eliminarCuerpo(usuario.getId(), id));
    }

    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<CuerpoResponseDTO> reactivarCuerpo(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(cuerpoService.reactivarCuerpo(usuario.getId(), id));
    }
}
