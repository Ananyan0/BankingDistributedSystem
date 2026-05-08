package com.banking.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Component
@Slf4j
@Order(-2)
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        String path = exchange.getRequest().getURI().getPath();

        HttpStatus status;
        String error;
        String message;

        if (ex instanceof ResponseStatusException rse) {
            status  = HttpStatus.valueOf(rse.getStatusCode().value());
            error   = status.getReasonPhrase();
            message = rse.getReason() != null ? rse.getReason() : ex.getMessage();
        } else if (ex instanceof java.net.ConnectException
                || ex.getClass().getName().contains("ConnectTimeout")) {
            status  = HttpStatus.SERVICE_UNAVAILABLE;
            error   = "Service Unavailable";
            message = "Downstream service is temporarily unavailable";
            log.error("Downstream connection failed for {}: {}", path, ex.getMessage());
        } else {
            status  = HttpStatus.INTERNAL_SERVER_ERROR;
            error   = "Internal Server Error";
            message = "An unexpected gateway error occurred";
            log.error("Gateway exception for {}: {}", path, ex.getMessage(), ex);
        }

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String body = """
                {"status":%d,"error":"%s","message":"%s","timestamp":"%s","path":"%s","fieldErrors":null}
                """.formatted(status.value(), error, message,
                        OffsetDateTime.now(ZoneOffset.UTC), path)
                .strip();

        DataBuffer buffer = response.bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }
}
