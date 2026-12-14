package com.defensa.gestion_militar.Controllers.Rest;

import com.defensa.gestion_militar.DTOs.Request.CuartelRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.CuartelResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.CuartelService;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cuarteles")
public class CuartelRestController {

    @Autowired
    private CuartelService cuartelService;

    @Autowired
    private UsuariosService usuariosService;

    @GetMapping
    public ResponseEntity<Page<CuartelResponseDTO>> listarCuarteles(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "estado", required = false) Boolean estado,
            @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(cuartelService.listarCuartelesPaginados(estado, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CuartelResponseDTO> obtenerCuartelPorId(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(cuartelService.obtenerCuartelPorId(usuario.getId(), id));
    }

    @PostMapping
    public ResponseEntity<CuartelResponseDTO> crearCuartel(@Valid @RequestBody CuartelRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cuartelService.guardarCuartel(usuario.getId(), dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CuartelResponseDTO> editarCuartel(
            @PathVariable Long id,
            @Valid @RequestBody CuartelRequestDTO dto) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(cuartelService.editarCuartel(usuario.getId(), id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<CuartelResponseDTO> eliminarCuartel(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(cuartelService.eliminarCuartel(usuario.getId(), id));
    }

    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<CuartelResponseDTO> reactivarCuartel(@PathVariable Long id) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(cuartelService.reactivarCuartel(usuario.getId(), id));
    }
}
