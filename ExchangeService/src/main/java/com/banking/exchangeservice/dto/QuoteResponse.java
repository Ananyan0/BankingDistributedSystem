package com.banking.exchangeservice.dto;

import com.banking.exchangeservice.enums.Currency;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record QuoteResponse(

        @Schema(description = "Source currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currencyIn,
        @Schema(description = "Target currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currencyOut,
        BigDecimal amountIn,
        BigDecimal amountOut,
        BigDecimal rate,
        String rateSource,
        String rateDate,
        OffsetDateTime quoteValidUntil
) {}
