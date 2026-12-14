package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.AuthRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.AuthResponseDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.JwtService;
import com.defensa.gestion_militar.Services.UsuariosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UsuariosService usuariosService;

    @Autowired
    private JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@RequestBody AuthRequestDTO authRequest) {
        UsuarioEntity usuario = usuariosService.validarLogin(authRequest.email(), authRequest.contrasenia());
        String token = jwtService.generarToken(usuario);

        String rol = (usuario.getRol() != null) ? usuario.getRol().getNombre() : "ROLE_SOLDADO";

        AuthResponseDTO response = new AuthResponseDTO(
                token,
                "Bearer",
                usuario.getId(),
                usuario.getEmail(),
                rol,
                usuario.getNombre() + " " + usuario.getApellido());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponseDTO> obtenerMiPerfil() {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        String rol = (usuario.getRol() != null) ? usuario.getRol().getNombre() : "ROLE_SOLDADO";

        AuthResponseDTO perfil = new AuthResponseDTO(
                null,
                "Bearer",
                usuario.getId(),
                usuario.getEmail(),
                rol,
                usuario.getNombre() + " " + usuario.getApellido());

        return ResponseEntity.ok(perfil);
    }
}
