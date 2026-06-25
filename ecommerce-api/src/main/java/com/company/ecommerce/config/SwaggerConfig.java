package com.company.ecommerce.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Swagger / OpenAPI Documentation Configuration
 *
 * Access at: http://localhost:8080/swagger-ui.html
 *
 * Spring generates the docs AUTOMATICALLY from:
 *   - @RestController endpoints
 *   - @RequestMapping, @GetMapping, @PostMapping etc.
 *   - DTOs and their @Schema annotations
 *   - @Operation, @Tag annotations you add
 *
 * Node.js equivalent:
 *   const swaggerUi   = require('swagger-ui-express');
 *   const swaggerJsdoc = require('swagger-jsdoc');
 *   app.use('/api-docs', swaggerUi.serve, swaggerUi.setup(swaggerJsdoc(options)));
 *
 * Spring does it with ZERO boilerplate — just add the dependency.
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Ecommerce API")
                .description("""
                    Production-grade Spring Boot 3 / Java 21 E-Commerce REST API.
                    
                    Features:
                    - JWT Authentication (access + refresh tokens)
                    - Role-based authorization (USER, ADMIN, MODERATOR)
                    - Paginated results with sorting
                    - Redis caching
                    - Flyway migrations
                    """)
                .version("v1.0.0")
                .contact(new Contact()
                    .name("Engineering Team")
                    .email("engineering@yourcompany.com"))
                .license(new License()
                    .name("MIT")
                    .url("https://opensource.org/licenses/MIT"))
            )
            .servers(List.of(
                new Server().url("http://localhost:8080").description("Local Development"),
                new Server().url("https://api.yourcompany.com").description("Production")
            ))
            // Global JWT security scheme — enables "Authorize" button in Swagger UI
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
            .components(new Components()
                .addSecuritySchemes("bearerAuth",
                    new SecurityScheme()
                        .name("bearerAuth")
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Paste your access token here (without 'Bearer ' prefix)")
                )
            );
    }
}
