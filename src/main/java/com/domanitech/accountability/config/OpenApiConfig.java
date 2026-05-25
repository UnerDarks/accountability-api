package com.domanitech.accountability.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração global do OpenAPI 3.0 (Swagger UI).
 * Define metadados da API, o servidor padrão e o esquema de autenticação JWT Bearer.
 * A UI fica disponível em {@code /swagger-ui/index.html} após a inicialização da aplicação.
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(
        title       = "Accountability System API",
        version     = "1.0.0",
        description = "API REST do Sistema de Prestação de Contas desenvolvido pela Domani Tech. "
                    + "Todos os endpoints protegidos exigem autenticação via JWT Bearer token.",
        contact = @Contact(
            name  = "Domani Tech",
            email = "contato@domanitech.com"
        )
    ),
    servers = {
        @Server(url = "http://localhost:8080", description = "Desenvolvimento local")
    },
    security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
    name        = "bearerAuth",
    type        = SecuritySchemeType.HTTP,
    scheme      = "bearer",
    bearerFormat = "JWT",
    description = "Informe o access token JWT obtido no endpoint POST /auth/login"
)
public class OpenApiConfig {
}
