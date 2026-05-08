package com.banking.transactionservice.config;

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

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Bean
    public OpenAPI transactionServiceOpenAPI() {
        OpenAPI api = new OpenAPI()
                .servers(List.of(new Server().url("/")))
                .info(new Info()
                        .title("Transaction Service API")
                        .version("1.0")
                        .description("Money transfer between bank accounts with guaranteed delivery"))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));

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
