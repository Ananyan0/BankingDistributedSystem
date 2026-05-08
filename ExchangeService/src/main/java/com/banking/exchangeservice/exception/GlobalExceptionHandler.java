package com.banking.exchangeservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@RestControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final HttpServletRequest httpServletRequest;

    record ErrorResponse(
            int status,
            String error,
            String message,
            String timestamp,
            String path,
            List<FieldError> fieldErrors) {}

    record FieldError(String field, String message) {}


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldError(e.getField(), e.getDefaultMessage()))
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Validation Failed",
                "Request validation failed", fieldErrors);
    }

    @ExceptionHandler(SameCurrencyException.class)
    public ResponseEntity<ErrorResponse> handleSameCurrency(SameCurrencyException ex) {
        return build(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage(), List.of());
    }


    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "Forbidden", ex.getMessage(), List.of());
    }


    @ExceptionHandler(ExchangeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ExchangeNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage(), List.of());
    }


    @ExceptionHandler(InvalidExchangeStateException.class)
    public ResponseEntity<ErrorResponse> handleInvalidState(InvalidExchangeStateException ex) {
        return build(HttpStatus.CONFLICT, "Conflict", ex.getMessage(), List.of());
    }


    @ExceptionHandler(ExchangeRateUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleRateUnavailable(ExchangeRateUnavailableException ex) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE);
        builder.header("Retry-After", "30");
        return builder.body(errorResponse(HttpStatus.SERVICE_UNAVAILABLE,
                "Service Unavailable", ex.getMessage(), List.of()));
    }


    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;
        String message = ex.getReason() != null ? ex.getReason() : ex.getMessage();
        return build(status, status.getReasonPhrase(), message, List.of());
    }


    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "An unexpected error occurred", List.of());
    }


    private ResponseEntity<ErrorResponse> build(HttpStatus status, String error,
                                                String message, List<FieldError> fieldErrors) {
        return ResponseEntity.status(status)
                .body(errorResponse(status, error, message, fieldErrors));
    }

    private ErrorResponse errorResponse(HttpStatus status, String error,
                                        String message, List<FieldError> fieldErrors) {
        return new ErrorResponse(
                status.value(),
                error,
                message,
                OffsetDateTime.now(ZoneOffset.UTC).toString(),
                httpServletRequest.getRequestURI(),
                fieldErrors);
    }
}
