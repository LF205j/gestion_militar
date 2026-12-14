package com.defensa.gestion_militar.Security;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Bean
    public OpenAPI gestionMilitarOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Gestión Militar – API REST (JSON)")
                        .description("API REST del Sistema de Gestión Militar con autenticación JWT Bearer y RBAC. "
                                + "1) Ejecute POST /api/auth/login para obtener su token. "
                                + "2) Presione el botón 'Authorize' en la esquina superior derecha e ingrese el token.")
                        .version("v1"))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }

    @Bean
    public GroupedOpenApi apiRestGroup() {
        return GroupedOpenApi.builder()
                .group("api-rest")
                .pathsToMatch(
                        "/api/auth/**",
                        "/api/perfil/**",
                        "/api/cuarteles/**",
                        "/api/companias/**",
                        "/api/cuerpos/**",
                        "/api/servicios/**",
                        "/api/usuarios/**",
                        "/api/roles/**",
                        "/api/asignaciones/**")
                .build();
    }
}
