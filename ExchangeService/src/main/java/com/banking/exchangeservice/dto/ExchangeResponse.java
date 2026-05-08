package com.banking.exchangeservice.dto;

import com.banking.exchangeservice.enums.Currency;
import com.banking.exchangeservice.enums.ExchangeStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ExchangeResponse(

        UUID id,
        UUID employeeId,
        @Schema(description = "Source currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currencyIn,
        BigDecimal amountIn,
        @Schema(description = "Target currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currencyOut,
        BigDecimal amountOut,
        BigDecimal appliedRate,
        @Schema(description = "Exchange status", implementation = ExchangeStatus.class, enumAsRef = true)
        ExchangeStatus status,
        String failureReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
