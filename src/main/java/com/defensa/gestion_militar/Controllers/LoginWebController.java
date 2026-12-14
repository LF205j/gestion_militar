package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Services.JwtService;
import com.defensa.gestion_militar.Services.UsuariosService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginWebController {

    @Autowired
    private UsuariosService usuariosService;

    @Autowired
    private JwtService jwtService;

    @GetMapping("/login")
    public String mostrarLogin() {
        return "login";
    }

    @PostMapping("/login")
    public String procesarLoginWeb(@RequestParam String email,
            @RequestParam String contrasenia,
            HttpServletResponse response) {
        // 1. Valida credenciales con BCrypt (lanza CredencialInvalidaException si falla)
        UsuarioEntity usuario = usuariosService.validarLogin(email, contrasenia);

        // 2. Genera el Token JWT
        String token = jwtService.generarToken(usuario);

        // 3. Guarda el Token en una Cookie HttpOnly para el navegador
        Cookie jwtCookie = new Cookie("jwtToken", token);
        jwtCookie.setHttpOnly(true);
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge(24 * 60 * 60); // 24 horas
        response.addCookie(jwtCookie);

        // 4. Establece autenticación inmediata en SecurityContext
        var authorities = java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(
                usuario.getRol() != null ? usuario.getRol().getNombre() : "ROLE_SOLDADO"));
        var authToken = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                usuario.getEmail(), null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authToken);

        // 5. Redirige al panel principal del usuario
        return "redirect:/api/home/" + usuario.getId();
    }

    @RequestMapping("/logout")
    public String logoutWeb(HttpServletRequest request, HttpServletResponse response) {
        // 1. Borra la cookie del token JWT en el navegador
        Cookie jwtCookie = new Cookie("jwtToken", "");
        jwtCookie.setHttpOnly(true);
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge(0);
        response.addCookie(jwtCookie);

        // 2. Limpia el contexto de seguridad y cualquier sesión HTTP residual (ej. FlashMap)
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        // 3. Evita que el navegador reutilice vistas cacheadas al volver atrás
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        return "redirect:/login?logout";
    }
}
