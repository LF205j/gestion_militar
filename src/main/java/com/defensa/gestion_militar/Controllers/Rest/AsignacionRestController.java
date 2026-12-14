package com.defensa.gestion_militar.Controllers.Rest;

import com.defensa.gestion_militar.DTOs.Request.AsignacionRequestDTO;
import com.defensa.gestion_militar.DTOs.Request.AsignacionServicioRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.ServicioHistorialDTO;
import com.defensa.gestion_militar.DTOs.Response.UsuarioResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Exceptions.ReglaNegocioException;
import com.defensa.gestion_militar.Services.AsignacionService;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/asignaciones")
public class AsignacionRestController {

    @Autowired
    private AsignacionService asignacionService;

    @Autowired
    private UsuariosService usuariosService;

    @GetMapping
    public ResponseEntity<List<UsuarioResponseDTO>> consultarAsignaciones(
            @RequestParam(value = "idCuartel", required = false) Long idCuartel,
            @RequestParam(value = "idCompania", required = false) Long idCompania,
            @RequestParam(value = "idCuerpo", required = false) Long idCuerpo,
            @RequestParam(value = "idServicio", required = false) Long idServicio) {

        if (idCuartel != null) {
            return ResponseEntity.ok(usuariosService.obtenerUsuariosPorCuartel(idCuartel));
        }
        if (idCompania != null) {
            return ResponseEntity.ok(usuariosService.obtenerUsuariosPorCompania(idCompania));
        }
        if (idCuerpo != null) {
            return ResponseEntity.ok(usuariosService.obtenerUsuariosPorCuerpo(idCuerpo));
        }
        if (idServicio != null) {
            return ResponseEntity.ok(usuariosService.obtenerUsuariosPorServicio(idServicio));
        }
        throw new ReglaNegocioException(
                "Debe indicar al menos un filtro: idCuartel, idCompania, idCuerpo o idServicio.");
    }

    @PostMapping("/cuartel")
    public ResponseEntity<UsuarioResponseDTO> asignarCuartel(@RequestBody AsignacionRequestDTO dto) {
        if (dto.idUsuario() == null || dto.idCuartel() == null) {
            throw new ReglaNegocioException("Debe enviar idUsuario e idCuartel.");
        }
        UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(asignacionService.AsignarCuartel(ejecutor.getId(), dto.idUsuario(), dto.idCuartel()));
    }

    @PostMapping("/compania")
    public ResponseEntity<UsuarioResponseDTO> asignarCompania(@RequestBody AsignacionRequestDTO dto) {
        if (dto.idUsuario() == null || dto.idCompania() == null) {
            throw new ReglaNegocioException("Debe enviar idUsuario e idCompania.");
        }
        UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity
                .ok(asignacionService.AsignarCompania(ejecutor.getId(), dto.idUsuario(), dto.idCompania()));
    }

    @PostMapping("/cuerpo")
    public ResponseEntity<UsuarioResponseDTO> asignarCuerpo(@RequestBody AsignacionRequestDTO dto) {
        if (dto.idUsuario() == null || dto.idCuerpo() == null) {
            throw new ReglaNegocioException("Debe enviar idUsuario e idCuerpo.");
        }
        UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(asignacionService.AsignarCuerpo(ejecutor.getId(), dto.idUsuario(), dto.idCuerpo()));
    }

    @PostMapping("/servicio")
    public ResponseEntity<ServicioHistorialDTO> asignarServicio(@Valid @RequestBody AsignacionServicioRequestDTO dto) {
        UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(asignacionService.asignarServicioConDTO(ejecutor.getId(), dto));
    }

    @PostMapping("/destinos")
    public ResponseEntity<UsuarioResponseDTO> asignarDestinos(@RequestBody AsignacionRequestDTO dto) {
        if (dto.idUsuario() == null) {
            throw new ReglaNegocioException("Debe enviar idUsuario.");
        }
        return ResponseEntity.ok(usuariosService.asignarDestinos(dto));
    }

    @PatchMapping("/reasignar/cuartel")
    public ResponseEntity<List<UsuarioResponseDTO>> reasignarCuartel(
            @RequestParam Long idOrigen,
            @RequestParam Long idDestino) {
        UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(asignacionService.ReasignarCuartel(ejecutor.getId(), idDestino, idOrigen));
    }

    @PatchMapping("/reasignar/compania")
    public ResponseEntity<List<UsuarioResponseDTO>> reasignarCompania(
            @RequestParam Long idOrigen,
            @RequestParam Long idDestino) {
        UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(asignacionService.ReasignarCompania(ejecutor.getId(), idDestino, idOrigen));
    }

    @PatchMapping("/reasignar/cuerpo")
    public ResponseEntity<List<UsuarioResponseDTO>> reasignarCuerpo(
            @RequestParam Long idOrigen,
            @RequestParam Long idDestino) {
        UsuarioEntity ejecutor = usuariosService.obtenerUsuarioLogueado();
        return ResponseEntity.ok(asignacionService.ReasignarCuerpo(ejecutor.getId(), idDestino, idOrigen));
    }
}
