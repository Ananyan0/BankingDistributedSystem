package com.banking.accountservice.dto.response;

import java.util.List;

public record ErrorResponse(
        int status,
        String error,
        String message,
        String timestamp,
        String path,
        List<FieldError> fieldErrors
) {
    public record FieldError(
            String field,
            String message
    ) {
    }
}
