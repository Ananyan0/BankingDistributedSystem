package com.banking.transactionservice.dto;

import com.banking.transactionservice.enums.Currency;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TransferRequest(

        @NotBlank
        String sourceAccountNumber,

        @NotBlank
        String destinationAccountNumber,

        @NotNull
        @DecimalMin(value = "0.01", inclusive = true)
        BigDecimal amount,

        @NotNull
        @Schema(description = "Transfer currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currency,

        @Size(max = 500)
        String description
) {}
