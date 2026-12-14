package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.AuthRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.AuthResponseDTO;
import com.defensa.gestion_militar.DTOs.Response.MenuCategoriaDTO;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.JwtService;
import com.defensa.gestion_militar.Services.NavbarService;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UsuariosService usuariosService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private NavbarService navbarService;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpirationMs;

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(
            @Valid @RequestBody AuthRequestDTO authRequest,
            HttpServletResponse httpResponse) {
        UsuarioEntity usuario = usuariosService.validarLogin(authRequest.email(), authRequest.contrasenia());
        String token = jwtService.generarToken(usuario);

        Cookie jwtCookie = new Cookie("jwtToken", token);
        jwtCookie.setHttpOnly(true);
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge((int) Math.max(60, jwtExpirationMs / 1000));
        httpResponse.addCookie(jwtCookie);

        AuthResponseDTO response = new AuthResponseDTO(
                token,
                "Bearer",
                usuario.getId(),
                usuario.getEmail(),
                usuario.getNombreRol(),
                usuario.getNombre() + " " + usuario.getApellido());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponseDTO> obtenerMiPerfil() {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        AuthResponseDTO perfil = new AuthResponseDTO(
                null,
                "Bearer",
                usuario.getId(),
                usuario.getEmail(),
                usuario.getNombreRol(),
                usuario.getNombre() + " " + usuario.getApellido());

        return ResponseEntity.ok(perfil);
    }

    @GetMapping("/menu")
    public ResponseEntity<List<MenuCategoriaDTO>> obtenerMenuDinamico() {
        return ResponseEntity.ok(navbarService.obtenerMenu());
    }
}
