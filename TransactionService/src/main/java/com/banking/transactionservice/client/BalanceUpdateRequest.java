package com.banking.transactionservice.client;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record BalanceUpdateRequest(

        @NotNull
        BigDecimal amount,

        @NotNull
        String operation,

        @NotBlank
        String reference
) {}
