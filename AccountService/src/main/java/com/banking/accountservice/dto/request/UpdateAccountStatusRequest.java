package com.banking.accountservice.dto.request;

import com.banking.accountservice.enums.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateAccountStatusRequest(
        @NotNull
        @Schema(description = "New account status (CLOSED not accepted here)", implementation = AccountStatus.class, enumAsRef = true)
        AccountStatus status
) {
}
