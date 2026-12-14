package com.defensa.gestion_militar.Security;

import com.defensa.gestion_militar.DTOs.Response.ErrorResponseDTO;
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
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/login", "/logout", "/error", "/css/**", "/js/**",
                                "/img/**", "/favicon.ico")
                        .permitAll()

                        // Cualquier ruta de la API / Web requiere estar autenticado con Token/Sesión:
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            String accept = request.getHeader("Accept");
                            if (accept != null && accept.contains("text/html")) {
                                response.sendRedirect("/login");
                            } else {
                                escribirErrorJson(response, HttpStatus.UNAUTHORIZED,
                                        "No autorizado: se requiere un token JWT válido.",
                                        request.getRequestURI());
                            }
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            String accept = request.getHeader("Accept");
                            if (accept != null && accept.contains("text/html")) {
                                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                                        "No tiene permisos para acceder a este recurso.");
                            } else {
                                escribirErrorJson(response, HttpStatus.FORBIDDEN,
                                        "Acceso denegado: no posee los permisos necesarios.",
                                        request.getRequestURI());
                            }
                        }))
                // Intercepta las peticiones y valida el Token JWT
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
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
