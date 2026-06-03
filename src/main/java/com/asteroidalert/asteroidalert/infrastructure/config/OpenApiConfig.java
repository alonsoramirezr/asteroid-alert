package com.asteroidalert.asteroidalert.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Asteroid Alert System API")
                        .description("""
                    REST API that monitors near-Earth asteroids using the NASA NeoWs API.
                    Built with Java 21, Spring Boot and Hexagonal Architecture.
                    
                    ## Authentication
                    Use POST /api/auth/login to get a JWT token.
                    Then click 'Authorize' and enter: Bearer {your_token}
                    """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Alonso")
                                .email("a.ramirez.160595@gmail.com")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Authentication",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Enter your JWT token")));
    }
}
