package com.banking.userservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SCHEME_BEARER = "Bearer Auth";

    @Bean
    public OpenAPI openAPI() {
        OpenAPI api = new OpenAPI()
                .servers(List.of(new Server().url("/")))
                .info(new Info()
                        .title("User Service API")
                        .version("1.0")
                        .description("""
                                Banking IAM — registration, authentication, token management.

                                **Authentication in Swagger (dev only):**
                                Call `POST /api/v1/auth/login` to receive an access token, \
                                then click the Authorize button and paste the token. \
                                The service will extract user identity from the JWT claims.
                                """))
                .components(new Components()
                        .addSecuritySchemes(SCHEME_BEARER, new SecurityScheme()
                                .name(SCHEME_BEARER)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(SCHEME_BEARER));


        api.addExtension("x-enumNames", true);

        return api;
    }

    @Bean
    public OpenApiCustomizer enumCustomizer() {
        return openApi -> openApi.getComponents()
                .getSchemas()
                .forEach((name, schema) -> {
                    if (schema.getEnum() != null && !schema.getEnum().isEmpty()) {
                        schema.setType("string");
                    }
                });
    }
}
