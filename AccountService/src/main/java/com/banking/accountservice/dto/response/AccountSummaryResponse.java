package com.banking.accountservice.dto.response;

import com.banking.accountservice.enums.AccountStatus;
import com.banking.accountservice.enums.AccountType;
import com.banking.accountservice.enums.Currency;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record AccountSummaryResponse(
        String accountNumber,
        @Schema(description = "Type of bank account", implementation = AccountType.class, enumAsRef = true)
        AccountType accountType,
        @Schema(description = "Account currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currency,
        BigDecimal balance,
        @Schema(description = "Current account status", implementation = AccountStatus.class, enumAsRef = true)
        AccountStatus status
) {
}
