package com.banking.exchangeservice.dto;

import com.banking.exchangeservice.enums.Currency;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ExchangeRequest(

        @NotNull
        @Schema(description = "Source currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currencyIn,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal amountIn,

        @NotNull
        @Schema(description = "Target currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currencyOut
) {}
