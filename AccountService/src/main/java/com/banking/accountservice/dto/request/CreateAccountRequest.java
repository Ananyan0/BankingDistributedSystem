package com.banking.accountservice.dto.request;

import com.banking.accountservice.enums.AccountType;
import com.banking.accountservice.enums.Currency;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CreateAccountRequest(
        @NotNull
        @Schema(description = "Type of the bank account", implementation = AccountType.class, enumAsRef = true)
        AccountType accountType,

        @NotNull
        @Schema(description = "Base currency of the account (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currency
) {
}
