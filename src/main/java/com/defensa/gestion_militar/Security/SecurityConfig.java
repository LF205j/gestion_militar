package com.defensa.gestion_militar.Security;

import com.defensa.gestion_militar.DTOs.Response.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                // Deshabilitamos el LogoutFilter por defecto para que POST /logout llegue a
                // WebViewController y elimine explícitamente la cookie HttpOnly "jwtToken".
                .logout(logout -> logout.disable())
                .headers(headers -> headers.cacheControl(cache -> {
                }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/login",
                                "/login", "/logout", "/error",
                                "/css/**", "/js/**", "/img/**", "/favicon.ico", "/favicon.svg",
                                "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                        .permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            if (esPeticionApiJson(request)) {
                                escribirErrorJson(response, HttpStatus.UNAUTHORIZED,
                                        "No autorizado: se requiere un Bearer token JWT válido.",
                                        request.getRequestURI());
                            } else {
                                response.sendRedirect("/login");
                            }
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            if (esPeticionApiJson(request)) {
                                escribirErrorJson(response, HttpStatus.FORBIDDEN,
                                        "Acceso denegado: no posee los permisos necesarios.",
                                        request.getRequestURI());
                            } else {
                                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                                        "No tiene permisos para acceder a este recurso.");
                            }
                        }))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private boolean esPeticionApiJson(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri != null && (uri.startsWith("/api/auth/")
                || uri.startsWith("/api/cuarteles")
                || uri.startsWith("/api/companias")
                || uri.startsWith("/api/cuerpos")
                || uri.startsWith("/api/servicios")
                || uri.startsWith("/api/usuarios")
                || uri.startsWith("/api/roles")
                || uri.startsWith("/api/asignaciones")
                || uri.startsWith("/api/perfil"))) {
            return true;
        }
        String accept = request.getHeader("Accept");
        return accept == null || !accept.contains("text/html");
    }

    private void escribirErrorJson(HttpServletResponse response, HttpStatus status, String mensaje, String path)
            throws java.io.IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ErrorResponseDTO errorDto = ErrorResponseDTO.of(
                status.value(), status.getReasonPhrase(), mensaje, path);
        response.getWriter().write(errorDto.toJson());
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
}
