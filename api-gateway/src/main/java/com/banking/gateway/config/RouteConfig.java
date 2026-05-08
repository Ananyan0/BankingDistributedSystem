package com.banking.gateway.config;

import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class RouteConfig {

    private final ServicesConfig servicesConfig;

    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()

                .route("user-service-api-docs", r -> r
                        .path("/api/v1/users/v3/api-docs")
                        .filters(f -> f.rewritePath("/api/v1/users/v3/api-docs", "/v3/api-docs"))
                        .uri(servicesConfig.getUserService().getUrl()))

                .route("account-service-api-docs", r -> r
                        .path("/api/v1/accounts/v3/api-docs")
                        .filters(f -> f.rewritePath("/api/v1/accounts/v3/api-docs", "/v3/api-docs"))
                        .uri(servicesConfig.getAccountService().getUrl()))

                .route("transaction-service-api-docs", r -> r
                        .path("/api/v1/transactions/v3/api-docs")
                        .filters(f -> f.rewritePath("/api/v1/transactions/v3/api-docs", "/v3/api-docs"))
                        .uri(servicesConfig.getTransactionService().getUrl()))

                .route("exchange-service-api-docs", r -> r
                        .path("/api/v1/exchanges/v3/api-docs")
                        .filters(f -> f.rewritePath("/api/v1/exchanges/v3/api-docs", "/v3/api-docs"))
                        .uri(servicesConfig.getExchangeService().getUrl()))

                .route("audit-service-api-docs", r -> r
                        .path("/api/v1/audit/v3/api-docs")
                        .filters(f -> f.rewritePath("/api/v1/audit/v3/api-docs", "/v3/api-docs"))
                        .uri(servicesConfig.getAuditService().getUrl()))

                .route("user-service-auth", r -> r
                        .path("/api/v1/auth/**")
                        .uri(servicesConfig.getUserService().getUrl()))

                .route("user-service-users", r -> r
                        .path("/api/v1/users/**")
                        .uri(servicesConfig.getUserService().getUrl()))

                .route("account-service", r -> r
                        .path("/api/v1/accounts/**")
                        .uri(servicesConfig.getAccountService().getUrl()))

                .route("transaction-service", r -> r
                        .path("/api/v1/transactions/**")
                        .uri(servicesConfig.getTransactionService().getUrl()))

                .route("exchange-service", r -> r
                        .path("/api/v1/exchanges/**")
                        .uri(servicesConfig.getExchangeService().getUrl()))

                .route("audit-service-audit", r -> r
                        .path("/api/v1/audit/**")
                        .uri(servicesConfig.getAuditService().getUrl()))

                .route("audit-service-reports", r -> r
                        .path("/api/v1/reports/**")
                        .uri(servicesConfig.getAuditService().getUrl()))

                .build();
    }
}
