package com.hrbackend.auth.config;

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
 * OpenAPI 3.0 / Swagger UI configuration.
 * Access at: http://localhost:8080/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI nexusHrOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("NexusHR Backend API")
                        .description("Enterprise HR Management System — REST API Documentation.\n\n"
                                + "**Modules:** Auth, Employee, Attendance, Leave, Payroll, Notification, Reports, Dashboard\n\n"
                                + "**Security:** JWT Bearer Token (obtain via `/auth/login` or `/auth/register`)")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("NexusHR Team")
                                .email("admin@nexushr.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Dev")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Auth"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Auth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Paste your JWT token (from /auth/login or /auth/register response)")));
    }
}
