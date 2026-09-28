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
    public ResponseEntity<?> login(@RequestBody AuthRequestDTO authRequest) {
        try {
            // Lectura de record: authRequest.email() y authRequest.contrasenia()
            UsuarioEntity usuario = usuariosService.validarLogin(authRequest.email(), authRequest.contrasenia());
            String token = jwtService.generarToken(usuario);

            // Obtener el nombre del rol desde la base de datos (ej: ROLE_OFICIAL)
            String rol = (usuario.getRol() != null) ? usuario.getRol().getNombre() : "ROLE_SOLDADO";

            AuthResponseDTO response = new AuthResponseDTO(
                    token,
                    "Bearer",
                    usuario.getId(),
                    usuario.getEmail(),
                    rol,
                    usuario.getNombre() + " " + usuario.getApellido());

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(401).body(e.getMessage());
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> obtenerMiPerfil() {
        try {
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
        } catch (RuntimeException e) {
            return ResponseEntity.status(401).body(e.getMessage());
        }
    }
}
