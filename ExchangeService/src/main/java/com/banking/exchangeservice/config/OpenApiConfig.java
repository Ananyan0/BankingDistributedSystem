package com.banking.exchangeservice.config;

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

    @Bean
    public OpenAPI openAPI() {
        OpenAPI api = new OpenAPI()
                .servers(List.of(new Server().url("/")))
                .info(new Info()
                        .title("Exchange Service API")
                        .version("1.0")
                        .description("Cash desk currency exchange. Employees record physical " +
                                "cash exchanges using live ECB rates from Frankfurter API. " +
                                "Every exchange produces a guaranteed audit event via Kafka."))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Auth"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Auth", new SecurityScheme()
                                .name("Bearer Auth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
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
