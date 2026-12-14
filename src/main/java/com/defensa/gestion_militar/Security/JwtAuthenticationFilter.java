package com.defensa.gestion_militar.Security;

import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import com.defensa.gestion_militar.Services.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtService jwtService;

    @Autowired
    private Repo_Usuarios repoUsuarios;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String token = null;

        // 1. Buscar token en Header Authorization (Postman / APIs)
        final String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }
        // 2. Si no viene en el header, buscar en las Cookies del navegador (Web)
        else if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("jwtToken".equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Validar token y autenticar dentro de un bloque protegido contra
        // excepciones
        try {
            final String userEmail = jwtService.extraerEmail(token);

            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Optional<UsuarioEntity> usuarioOpt = repoUsuarios.findByEmail(userEmail);

                if (usuarioOpt.isPresent()) {
                    UsuarioEntity usuario = usuarioOpt.get();

                    if (jwtService.esTokenValido(token, usuario)) {
                        String rol = jwtService.extraerRol(token);
                        var authorities = List.of(new SimpleGrantedAuthority(rol));

                        var authToken = new UsernamePasswordAuthenticationToken(
                                usuario.getEmail(),
                                null,
                                authorities);
                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authToken);
                    }
                }
            }
        } catch (Exception e) {
            // Si el token está vencido, alterado o es inválido, no se autentica
        }

        filterChain.doFilter(request, response);
    }
}
