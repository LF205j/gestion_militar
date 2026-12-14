package com.defensa.gestion_militar.Controllers.Rest;

import com.defensa.gestion_militar.DTOs.Request.CompaniaRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CompaniaResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.CompaniaService;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/companias")
public class CompaniaRestController {

    @Autowired
    private CompaniaService companiaService;

    @Autowired
    private UsuariosService usuariosService;

    @GetMapping
    public ResponseEntity<Page<CompaniaResponseDTO>> listarCompanias(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(companiaService.listarCompaniasPaginadas(estado, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompaniaResponseDTO> obtenerCompaniaPorId(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(companiaService.obtenerCompaniaPorId(usuario.getId(), id));
    }

    @PostMapping
    public ResponseEntity<CompaniaResponseDTO> crearCompania(@Valid @RequestBody CompaniaRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(companiaService.guardarCompania(usuario.getId(), dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompaniaResponseDTO> editarCompania(
            @PathVariable Long id,
            @Valid @RequestBody CompaniaRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(companiaService.editarCompania(usuario.getId(), id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<CompaniaResponseDTO> eliminarCompania(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(companiaService.eliminarCompania(usuario.getId(), id));
    }

    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<CompaniaResponseDTO> reactivarCompania(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(companiaService.reactivarCompania(usuario.getId(), id));
    }
}
